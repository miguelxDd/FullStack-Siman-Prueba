package com.simanPrueba.fullstack_bakend.servicio;

import com.simanPrueba.fullstack_bakend.domain.*;
import com.simanPrueba.fullstack_bakend.repositorio.AsientoRepositorio;
import com.simanPrueba.fullstack_bakend.repositorio.ParamConfigRepositorio;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Servicio de Contabilización Automática.
 * 
 * Para cada movimiento de inventario, consulta param_config y genera
 * asiento contable con detalles en la misma transacción.
 * 
 * Características:
 * - Valida total_debe = total_haber
 * - Monto = cantidad * costo_unitario (o costo_promedio según tipo)
 * - Guarda referencia: movimiento.id, producto.codigo, bodega.codigo
 * - Anulación crea asiento inverso si política lo exige
 * - Activado por bandera: inventory.accounting.autoPost
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ContabilizacionService {
    
    private final ParamConfigRepositorio paramConfigRepo;
    private final AsientoRepositorio asientoRepo;
    
    @Value("${inventory.accounting.autoPost:true}")
    private boolean autoPostEnabled;
    
    /**
     * Genera asiento contable automático para un movimiento de inventario.
     * 
     * @param movimiento Movimiento que dispara la contabilización
     * @param costoUnitarioReal Costo unitario real (puede ser costo promedio para SALIDA)
     * @param usuario Usuario que ejecuta la contabilización
     * @return Asiento generado (o null si no aplica)
     */
    @Transactional
    public Asiento generarAsientoParaMovimiento(Movimiento movimiento, 
                                                 BigDecimal costoUnitarioReal, 
                                                 String usuario) {
        
        if (!autoPostEnabled) {
            log.debug("Contabilización automática desactivada (inventory.accounting.autoPost=false)");
            return null;
        }
        
        // Mapear tipo de movimiento a evento de param_config
        ParamConfig.EventoInventario evento = mapearTipoAEvento(movimiento.getTipo());
        if (evento == null) {
            log.warn("No se pudo mapear tipo de movimiento {} a evento de param_config", movimiento.getTipo());
            return null;
        }
        
        // Buscar configuración activa
        ParamConfig config = paramConfigRepo.findByEventoActivo(evento)
                .orElse(null);
        
        if (config == null) {
            log.warn("No existe configuración activa para evento {}", evento);
            return null;
        }
        
        if (!config.debeGenerarAsiento()) {
            log.debug("Configuración {} no requiere generación de asiento (aplica_asiento=false)", evento);
            return null;
        }
        
        // Validar cuentas
        if (config.getCuentaDebe() == null || config.getCuentaHaber() == null) {
            log.error("Configuración {} tiene cuentas NULL: debe={}, haber={}", 
                      evento, config.getCuentaDebe(), config.getCuentaHaber());
            return null;
        }
        
        if (!config.getCuentaDebe().esActiva() || !config.getCuentaHaber().esActiva()) {
            log.error("Configuración {} tiene cuentas inactivas", evento);
            return null;
        }
        
        if (!config.getCuentaDebe().esHoja() || !config.getCuentaHaber().esHoja()) {
            log.error("Configuración {} tiene cuentas que no aceptan movimiento", evento);
            return null;
        }
        
        // Calcular monto
        BigDecimal monto = movimiento.getCantidad().multiply(costoUnitarioReal);
        
        // Generar glosa interpolada
        String glosa = config.generarGlosa(
                movimiento.getProducto().getNombre(),
                movimiento.getBodega().getNombre(),
                movimiento.getCantidad().toString()
        );
        
        // Generar referencia: "MOV:{movimientoId}|PROD:{productoCodigo}|BOD:{bodegaCodigo}"
        String referencia = String.format("MOV:%s|PROD:%s|BOD:%s", 
                                          movimiento.getId(),
                                          movimiento.getProducto().getCodigo(),
                                          movimiento.getBodega().getCodigo());
        
        // Crear asiento
        Asiento asiento = Asiento.builder()
                .numero(generarNumeroAsiento())
                .fecha(LocalDate.ofInstant(movimiento.getFecha(), java.time.ZoneId.systemDefault()))
                .glosa(glosa + " - Ref: " + referencia)
                .origen(Asiento.OrigenAsiento.AUTOMATICO_INVENTARIO)
                .estado(Asiento.EstadoAsiento.PENDIENTE)
                .totalDebe(monto)
                .totalHaber(monto)
                .build();
        
        // Crear detalles
        AsientoDetalle detalleDebe = AsientoDetalle.builder()
                .asiento(asiento)
                .ordenLinea(1)
                .cuenta(config.getCuentaDebe())
                .montoDebe(monto)
                .montoHaber(null)
                .glosaDetalle(glosa)
                .build();
        
        AsientoDetalle detalleHaber = AsientoDetalle.builder()
                .asiento(asiento)
                .ordenLinea(2)
                .cuenta(config.getCuentaHaber())
                .montoDebe(null)
                .montoHaber(monto)
                .glosaDetalle(glosa)
                .build();
        
        asiento.agregarDetalle(detalleDebe);
        asiento.agregarDetalle(detalleHaber);
        
        // Validar balance
        if (!asiento.estaBalanceado()) {
            log.error("Asiento generado NO está balanceado: debe={}, haber={}", 
                      asiento.getTotalDebe(), asiento.getTotalHaber());
            throw new IllegalStateException("Asiento contable desbalanceado");
        }
        
        // Guardar
        asiento = asientoRepo.save(asiento);
        
        // Contabilizar inmediatamente
        asiento.contabilizar(usuario);
        asientoRepo.save(asiento);
        
        log.info("Asiento {} generado y contabilizado para movimiento {} (evento: {}, monto: {})", 
                 asiento.getNumero(), movimiento.getId(), evento, monto);
        
        return asiento;
    }
    
    /**
     * Genera asiento inverso al anular un movimiento.
     */
    @Transactional
    public Asiento generarAsientoInverso(Movimiento movimientoAnulado, 
                                          BigDecimal costoUnitarioOriginal,
                                          String usuario) {
        
        if (!autoPostEnabled) {
            return null;
        }
        
        ParamConfig.EventoInventario evento = mapearTipoAEvento(movimientoAnulado.getTipo());
        if (evento == null) return null;
        
        ParamConfig config = paramConfigRepo.findByEventoActivo(evento).orElse(null);
        if (config == null || !config.debeGenerarAsiento()) {
            return null;
        }
        
        // Calcular monto
        BigDecimal monto = movimientoAnulado.getCantidad().multiply(costoUnitarioOriginal);
        
        String glosa = String.format("ANULACIÓN - %s", config.generarGlosa(
                movimientoAnulado.getProducto().getNombre(),
                movimientoAnulado.getBodega().getNombre(),
                movimientoAnulado.getCantidad().toString()
        ));
        
        // Crear asiento inverso (DEBE ↔ HABER)
        Asiento asientoInverso = Asiento.builder()
                .numero(generarNumeroAsiento())
                .fecha(LocalDate.now())
                .glosa(glosa + " - Motivo: " + movimientoAnulado.getAnuladoMotivo())
                .origen(Asiento.OrigenAsiento.AUTOMATICO_INVENTARIO)
                .estado(Asiento.EstadoAsiento.PENDIENTE)
                .totalDebe(monto)
                .totalHaber(monto)
                .build();
        
        // Invertir debe/haber
        AsientoDetalle detalleDebeInv = AsientoDetalle.builder()
                .asiento(asientoInverso)
                .ordenLinea(1)
                .cuenta(config.getCuentaHaber()) // INVERTIDO
                .montoDebe(monto)
                .montoHaber(null)
                .glosaDetalle(glosa)
                .build();
        
        AsientoDetalle detalleHaberInv = AsientoDetalle.builder()
                .asiento(asientoInverso)
                .ordenLinea(2)
                .cuenta(config.getCuentaDebe()) // INVERTIDO
                .montoDebe(null)
                .montoHaber(monto)
                .glosaDetalle(glosa)
                .build();
        
        asientoInverso.agregarDetalle(detalleDebeInv);
        asientoInverso.agregarDetalle(detalleHaberInv);
        
        asientoInverso = asientoRepo.save(asientoInverso);
        asientoInverso.contabilizar(usuario);
        asientoRepo.save(asientoInverso);
        
        log.info("Asiento inverso {} generado para anulación de movimiento {}", 
                 asientoInverso.getNumero(), movimientoAnulado.getId());
        
        return asientoInverso;
    }
    
    private ParamConfig.EventoInventario mapearTipoAEvento(Movimiento.TipoMovimiento tipo) {
        return switch (tipo) {
            case INICIAL -> ParamConfig.EventoInventario.INICIAL;
            case ENTRADA -> ParamConfig.EventoInventario.ENTRADA_COMPRA;
            case SALIDA -> ParamConfig.EventoInventario.SALIDA_VENTA;
            case AJUSTE_POS -> ParamConfig.EventoInventario.ENTRADA_AJUSTE_POS;
            case AJUSTE_NEG -> ParamConfig.EventoInventario.SALIDA_AJUSTE_NEG;
            case TRANSFER -> null; // TRANSFER no genera asiento (usa TRANSFER_OUT/IN en BD pero no aplica_asiento)
        };
    }
    
    private String generarNumeroAsiento() {
        String year = String.valueOf(LocalDate.now().getYear());
        Integer ultimo = asientoRepo.findUltimoNumeroByYear(year);
        int siguiente = (ultimo != null ? ultimo : 0) + 1;
        return String.format("%s-%05d", year, siguiente);
    }
}
