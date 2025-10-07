package com.simanPrueba.fullstack_bakend.servicio;

import com.simanPrueba.fullstack_bakend.domain.*;
import com.simanPrueba.fullstack_bakend.exception.MovimientoDuplicadoException;
import com.simanPrueba.fullstack_bakend.exception.StockInsuficienteException;
import com.simanPrueba.fullstack_bakend.repositorio.*;
import com.simanPrueba.fullstack_bakend.util.RetryHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

/**
 * Servicio de Movimientos de Inventario.
 * 
 * Implementa lógica de:
 * - Costo promedio ponderado
 * - Validación de stock
 * - Idempotency key
 * - Pessimistic locking (concurrencia)
 * - Generación de kardex
 * - Integración con contabilidad
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class MovimientoService {
    
    private final MovimientoRepositorio movimientoRepo;
    private final ProductoBodegaRepositorio productoBodegaRepo;
    private final ProductoRepositorio productoRepo;
    private final BodegaRepositorio bodegaRepo;
    private final KardexRepositorio kardexRepo;
    private final ContabilizacionService contabilizacionService;
    
    /**
     * Registra existencias iniciales (inventario inicial).
     * Establece el costo promedio inicial.
     * Implementa reintentos automáticos para manejo de deadlocks.
     */
    @Transactional
    public Movimiento registrarExistenciaInicial(Long productoId, Long bodegaId, 
                                                   BigDecimal cantidad, BigDecimal costoUnitario,
                                                   Instant fecha, String idempotencyKey, 
                                                   String usuario) {
        
        return RetryHelper.executeWithRetry(
            () -> registrarExistenciaInicialInternal(productoId, bodegaId, cantidad, costoUnitario, fecha, idempotencyKey, usuario),
            "registrarExistenciaInicial-" + productoId + "-" + bodegaId
        );
    }
    
    /**
     * Implementación interna de registrarExistenciaInicial (para reintentos).
     */
    @Transactional
    private Movimiento registrarExistenciaInicialInternal(Long productoId, Long bodegaId, 
                                                   BigDecimal cantidad, BigDecimal costoUnitario,
                                                   Instant fecha, String idempotencyKey, 
                                                   String usuario) {
        
        // Validar idempotency
        validarIdempotency(idempotencyKey);
        
        // Bloqueo pesimista
        ProductoBodega pb = productoBodegaRepo.findByProductoIdAndBodegaIdForUpdate(productoId, bodegaId)
                .orElseThrow(() -> new IllegalArgumentException("Asignación producto-bodega no encontrada"));
        
        if (pb.getStockActual().compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException("Ya existe stock en esta bodega. Use AJUSTE_POS si necesita corregir");
        }
        
        // Crear movimiento
        Movimiento mov = Movimiento.builder()
                .id(UUID.randomUUID())
                .tipo(Movimiento.TipoMovimiento.INICIAL)
                .producto(pb.getProducto())
                .bodega(pb.getBodega())
                .cantidad(cantidad)
                .costoUnitario(costoUnitario)
                .fecha(fecha)
                .observacion("Inventario inicial")
                .idempotencyKey(idempotencyKey)
                .estado(Movimiento.EstadoMovimiento.REGISTRADO)
                .build();
        
        mov = movimientoRepo.save(mov);
        
        // Actualizar stock
        pb.setStockActual(cantidad);
        productoBodegaRepo.save(pb);
        
        // Crear kardex
        Kardex kardex = Kardex.builder()
                .movimiento(mov)
                .producto(pb.getProducto())
                .bodega(pb.getBodega())
                .fecha(fecha)
                .cantidadIn(cantidad)
                .cantidadOut(BigDecimal.ZERO)
                .costoUnitario(costoUnitario)
                .saldoCantidad(cantidad)
                .saldoValor(cantidad.multiply(costoUnitario))
                .metodoValoracion(Kardex.MetodoValoracion.PROMEDIO)
                .build();
        
        kardexRepo.save(kardex);
        
        // Contabilizar
        contabilizacionService.generarAsientoParaMovimiento(mov, costoUnitario, usuario);
        
        log.info("Existencia inicial registrada: {} unidades de producto {} en bodega {} (costo: {})",
                 cantidad, productoId, bodegaId, costoUnitario);
        
        return mov;
    }
    
    /**
     * Registra ENTRADA (compra, ajuste positivo).
     * Recalcula costo promedio ponderado.
     * Implementa reintentos automáticos para manejo de deadlocks.
     */
    @Transactional
    public Movimiento registrarEntrada(Long productoId, Long bodegaId,
                                        BigDecimal cantidad, BigDecimal costoUnitario,
                                        Instant fecha, String descripcion,
                                        String referenciaExterna, String idempotencyKey,
                                        String usuario, Movimiento.TipoMovimiento tipoEntrada) {
        
        return RetryHelper.executeWithRetry(
            () -> registrarEntradaInternal(productoId, bodegaId, cantidad, costoUnitario, fecha, descripcion, referenciaExterna, idempotencyKey, usuario, tipoEntrada),
            "registrarEntrada-" + productoId + "-" + bodegaId
        );
    }
    
    /**
     * Implementación interna de registrarEntrada (para reintentos).
     */
    @Transactional
    private Movimiento registrarEntradaInternal(Long productoId, Long bodegaId,
                                        BigDecimal cantidad, BigDecimal costoUnitario,
                                        Instant fecha, String descripcion,
                                        String referenciaExterna, String idempotencyKey,
                                        String usuario, Movimiento.TipoMovimiento tipoEntrada) {
        
        validarIdempotency(idempotencyKey);
        
        if (tipoEntrada != Movimiento.TipoMovimiento.ENTRADA && 
            tipoEntrada != Movimiento.TipoMovimiento.AJUSTE_POS) {
            throw new IllegalArgumentException("Tipo debe ser ENTRADA o AJUSTE_POS");
        }
        
        // Bloqueo pesimista
        ProductoBodega pb = productoBodegaRepo.findByProductoIdAndBodegaIdForUpdate(productoId, bodegaId)
                .orElseThrow(() -> new IllegalArgumentException("Asignación producto-bodega no encontrada"));
        
        // Obtener último kardex para calcular nuevo promedio
        Kardex ultimoKardex = kardexRepo.findUltimoByProductoBodega(productoId, bodegaId).orElse(null);
        
        BigDecimal saldoCantidadAnterior = ultimoKardex != null ? ultimoKardex.getSaldoCantidad() : BigDecimal.ZERO;
        BigDecimal saldoValorAnterior = ultimoKardex != null ? ultimoKardex.getSaldoValor() : BigDecimal.ZERO;
        
        // Nuevo saldo
        BigDecimal nuevoSaldoCantidad = saldoCantidadAnterior.add(cantidad);
        BigDecimal nuevoSaldoValor = saldoValorAnterior.add(cantidad.multiply(costoUnitario));
        
        // Costo promedio ponderado
        BigDecimal nuevoCostoPromedio = nuevoSaldoCantidad.compareTo(BigDecimal.ZERO) > 0
                ? nuevoSaldoValor.divide(nuevoSaldoCantidad, 6, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        
        // Crear movimiento
        Movimiento mov = Movimiento.builder()
                .id(UUID.randomUUID())
                .tipo(tipoEntrada)
                .producto(pb.getProducto())
                .bodega(pb.getBodega())
                .cantidad(cantidad)
                .costoUnitario(costoUnitario)
                .fecha(fecha)
                .observacion(descripcion)
                .referencia(referenciaExterna)
                .idempotencyKey(idempotencyKey)
                .estado(Movimiento.EstadoMovimiento.REGISTRADO)
                .build();
        
        mov = movimientoRepo.save(mov);
        
        // Actualizar stock
        pb.setStockActual(nuevoSaldoCantidad);
        productoBodegaRepo.save(pb);
        
        // Crear kardex
        Kardex kardex = Kardex.builder()
                .movimiento(mov)
                .producto(pb.getProducto())
                .bodega(pb.getBodega())
                .fecha(fecha)
                .cantidadIn(cantidad)
                .cantidadOut(BigDecimal.ZERO)
                .costoUnitario(costoUnitario)
                .saldoCantidad(nuevoSaldoCantidad)
                .saldoValor(nuevoSaldoValor)
                .metodoValoracion(Kardex.MetodoValoracion.PROMEDIO)
                .build();
        
        kardexRepo.save(kardex);
        
        // Contabilizar con costo unitario de compra
        contabilizacionService.generarAsientoParaMovimiento(mov, costoUnitario, usuario);
        
        log.info("Entrada registrada: {} unidades (costo: {}, nuevo promedio: {})", 
                 cantidad, costoUnitario, nuevoCostoPromedio);
        
        return mov;
    }
    
    /**
     * Registra SALIDA (venta, consumo, ajuste negativo).
     * Usa costo promedio actual.
     * Implementa reintentos automáticos para manejo de deadlocks.
     */
    @Transactional
    public Movimiento registrarSalida(Long productoId, Long bodegaId,
                                       BigDecimal cantidad, Instant fecha,
                                       String descripcion, String referenciaExterna,
                                       String idempotencyKey, String usuario,
                                       Movimiento.TipoMovimiento tipoSalida) {
        
        return RetryHelper.executeWithRetry(
            () -> registrarSalidaInternal(productoId, bodegaId, cantidad, fecha, descripcion, referenciaExterna, idempotencyKey, usuario, tipoSalida),
            "registrarSalida-" + productoId + "-" + bodegaId
        );
    }
    
    /**
     * Implementación interna de registrarSalida (para reintentos).
     */
    @Transactional
    private Movimiento registrarSalidaInternal(Long productoId, Long bodegaId,
                                       BigDecimal cantidad, Instant fecha,
                                       String descripcion, String referenciaExterna,
                                       String idempotencyKey, String usuario,
                                       Movimiento.TipoMovimiento tipoSalida) {
        
        validarIdempotency(idempotencyKey);
        
        if (tipoSalida != Movimiento.TipoMovimiento.SALIDA && 
            tipoSalida != Movimiento.TipoMovimiento.AJUSTE_NEG) {
            throw new IllegalArgumentException("Tipo debe ser SALIDA o AJUSTE_NEG");
        }
        
        // Bloqueo pesimista
        ProductoBodega pb = productoBodegaRepo.findByProductoIdAndBodegaIdForUpdate(productoId, bodegaId)
                .orElseThrow(() -> new IllegalArgumentException("Asignación producto-bodega no encontrada"));
        
        // Validar stock suficiente
        if (!pb.tieneStockSuficiente(cantidad)) {
            throw new StockInsuficienteException(productoId, bodegaId, pb.getStockActual(), cantidad);
        }
        
        // Obtener último kardex para costo promedio
        Kardex ultimoKardex = kardexRepo.findUltimoByProductoBodega(productoId, bodegaId)
                .orElseThrow(() -> new IllegalStateException("No existe kardex previo para calcular costo"));
        
        BigDecimal costoPromedioActual = ultimoKardex.calcularCostoPromedioResultante();
        
        // Nuevo saldo
        BigDecimal nuevoSaldoCantidad = ultimoKardex.getSaldoCantidad().subtract(cantidad);
        BigDecimal valorSalida = cantidad.multiply(costoPromedioActual);
        BigDecimal nuevoSaldoValor = ultimoKardex.getSaldoValor().subtract(valorSalida);
        
        // Crear movimiento (costo unitario = promedio actual)
        Movimiento mov = Movimiento.builder()
                .id(UUID.randomUUID())
                .tipo(tipoSalida)
                .producto(pb.getProducto())
                .bodega(pb.getBodega())
                .cantidad(cantidad)
                .costoUnitario(costoPromedioActual)
                .fecha(fecha)
                .observacion(descripcion)
                .referencia(referenciaExterna)
                .idempotencyKey(idempotencyKey)
                .estado(Movimiento.EstadoMovimiento.REGISTRADO)
                .build();
        
        mov = movimientoRepo.save(mov);
        
        // Actualizar stock
        pb.setStockActual(nuevoSaldoCantidad);
        productoBodegaRepo.save(pb);
        
        // Crear kardex
        Kardex kardex = Kardex.builder()
                .movimiento(mov)
                .producto(pb.getProducto())
                .bodega(pb.getBodega())
                .fecha(fecha)
                .cantidadIn(BigDecimal.ZERO)
                .cantidadOut(cantidad)
                .costoUnitario(costoPromedioActual)
                .saldoCantidad(nuevoSaldoCantidad)
                .saldoValor(nuevoSaldoValor)
                .metodoValoracion(Kardex.MetodoValoracion.PROMEDIO)
                .build();
        
        kardexRepo.save(kardex);
        
        // Contabilizar con costo promedio
        contabilizacionService.generarAsientoParaMovimiento(mov, costoPromedioActual, usuario);
        
        log.info("Salida registrada: {} unidades (costo promedio: {})", cantidad, costoPromedioActual);
        
        return mov;
    }
    
    /**
     * Registra TRANSFERENCIA entre bodegas (OUT + IN transaccional).
     */
    @Transactional
    public UUID registrarTransferencia(Long productoId, Long bodegaOrigenId, Long bodegaDestinoId,
                                        BigDecimal cantidad, Instant fecha, String descripcion,
                                        String idempotencyKey, String usuario) {
        
        validarIdempotency(idempotencyKey);
        
        // Salida de bodega origen
        String idempKeyOut = idempotencyKey + "-OUT";
        Movimiento movOut = registrarSalida(productoId, bodegaOrigenId, cantidad, fecha,
                                             "TRANSFER OUT: " + descripcion, null,
                                             idempKeyOut, usuario, Movimiento.TipoMovimiento.SALIDA);
        
        // Entrada a bodega destino (mismo costo promedio)
        String idempKeyIn = idempotencyKey + "-IN";
        registrarEntrada(productoId, bodegaDestinoId, cantidad, movOut.getCostoUnitario(),
                        fecha, "TRANSFER IN: " + descripcion, null,
                        idempKeyIn, usuario, Movimiento.TipoMovimiento.ENTRADA);
        
        log.info("Transferencia completada: {} → {} ({} unidades)", bodegaOrigenId, bodegaDestinoId, cantidad);
        
        return movOut.getId(); // Retorna ID del movimiento OUT como referencia
    }
    
    /**
     * Anula un movimiento y genera asiento inverso.
     */
    @Transactional
    public void anularMovimiento(UUID movimientoId, String motivo, String usuario) {
        
        Movimiento mov = movimientoRepo.findById(movimientoId)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento no encontrado"));
        
        if (mov.getEstado() == Movimiento.EstadoMovimiento.ANULADO) {
            throw new IllegalStateException("El movimiento ya está anulado");
        }
        
        // Bloqueo pesimista
        ProductoBodega pb = productoBodegaRepo.findByProductoIdAndBodegaIdForUpdate(
                mov.getProducto().getId(), mov.getBodega().getId())
                .orElseThrow();
        
        // Revertir stock
        if (mov.getTipo() == Movimiento.TipoMovimiento.ENTRADA ||
            mov.getTipo() == Movimiento.TipoMovimiento.INICIAL ||
            mov.getTipo() == Movimiento.TipoMovimiento.AJUSTE_POS) {
            
            // Era entrada → restar
            BigDecimal nuevoStock = pb.getStockActual().subtract(mov.getCantidad());
            if (nuevoStock.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalStateException("No se puede anular: resultaría en stock negativo");
            }
            pb.setStockActual(nuevoStock);
            
        } else if (mov.getTipo() == Movimiento.TipoMovimiento.SALIDA ||
                   mov.getTipo() == Movimiento.TipoMovimiento.AJUSTE_NEG) {
            
            // Era salida → sumar
            pb.setStockActual(pb.getStockActual().add(mov.getCantidad()));
        }
        
        productoBodegaRepo.save(pb);
        
        // Anular movimiento
        mov.anular(motivo, usuario);
        movimientoRepo.save(mov);
        
        // Generar asiento inverso
        contabilizacionService.generarAsientoInverso(mov, mov.getCostoUnitario(), usuario);
        
        log.info("Movimiento {} anulado por: {}", movimientoId, motivo);
    }
    
    private void validarIdempotency(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("idempotencyKey es obligatorio");
        }
        
        movimientoRepo.findByIdempotencyKey(idempotencyKey).ifPresent(movExistente -> {
            throw new MovimientoDuplicadoException(idempotencyKey, movExistente.getId());
        });
    }
}
