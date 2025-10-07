package com.simanPrueba.fullstack_bakend.servicio;

import com.simanPrueba.fullstack_bakend.dto.MovimientoCrearDTO;
import com.simanPrueba.fullstack_bakend.dto.MovimientoRespDTO;
import com.simanPrueba.fullstack_bakend.entidad.*;
import com.simanPrueba.fullstack_bakend.repositorio.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * @deprecated Servicio del sistema legacy de inventario. Usar MovimientoService con domain.Movimiento
 */
@Deprecated
// @Service // Comentado - usa entidades legacy deprecadas
public class InventarioServicio {

    private final ExistenciaRepositorio existenciaRepositorio;
    private final MovimientoCabRepositorio movimientoCabRepositorio;
    // KardexRepositorio y IdempotencyRepositorio eliminados - este servicio es legacy
    // Para nuevos movimientos usar MovimientoService que usa domain.Kardex

    public InventarioServicio(ExistenciaRepositorio existenciaRepositorio,
                              MovimientoCabRepositorio movimientoCabRepositorio) {
        this.existenciaRepositorio = existenciaRepositorio;
        this.movimientoCabRepositorio = movimientoCabRepositorio;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public MovimientoRespDTO confirmarMovimiento(Long movimientoId, Long usuarioId, String deviceInfo) {
        // 1) recuperar el movimiento
        MovimientoCab mov = movimientoCabRepositorio.findById(movimientoId)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento no encontrado"));

        if (!"BORRADOR".equals(mov.getEstado())) {
            throw new IllegalStateException("Sólo se pueden confirmar movimientos en estado BORRADOR");
        }

        // 2) Para cada línea, cargar existencia FOR UPDATE usando repositorio
        for (MovimientoLinea linea : mov.getLineas()) {
            Optional<Existencia> opc = existenciaRepositorio.findForUpdate(linea.getProductoId(), mov.getBodegaId(), mov.getUbicacionId());
            Existencia ex = opc.orElseGet(() -> {
                Existencia n = new Existencia();
                n.setProductoId(linea.getProductoId());
                n.setBodegaId(mov.getBodegaId());
                n.setUbicacionId(mov.getUbicacionId());
                n.setQtyOnHand(BigDecimal.ZERO);
                n.setQtyReservada(BigDecimal.ZERO);
                return n;
            });

            BigDecimal cambio = linea.getCantidad();
            if ("OUT".equalsIgnoreCase(mov.getTipo())) cambio = cambio.negate();
            if ("ADJUST".equalsIgnoreCase(mov.getTipo())) {
                // ADJUST puede ser positivo o negativo según data; aquí asumimos cantidad>0 y motivo previo
                // Para ajustes negativos indicaremos cantidad negativa en la línea si corresponde
            }

            BigDecimal before = ex.getQtyOnHand();
            BigDecimal after = before.add(cambio);
            if (after.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalStateException("Stock insuficiente para producto " + linea.getProductoId());
            }

            ex.setQtyOnHand(after);
            existenciaRepositorio.save(ex);

            // insertar registro de kardex
            Kardex k = new Kardex();
            k.setMovimientoId(mov.getId());
            k.setDocRef(mov.getRefDoc());
            k.setUsuarioId(usuarioId);
            k.setProductoId(linea.getProductoId());
            k.setBodegaId(mov.getBodegaId());
            k.setUbicacionId(mov.getUbicacionId());
            k.setCambio(cambio);
            k.setQtyBefore(before);
            k.setQtyAfter(after);
            k.setDeviceInfo(deviceInfo);
            // TODO: Este servicio es legacy - usar MovimientoService para nuevos movimientos
            // kardexRepositorio.save(k); // Comentado: incompatibilidad con domain.Kardex
        }

        // marcar movimiento como confirmado
        mov.setEstado("CONFIRMADO");
        movimientoCabRepositorio.save(mov);

        MovimientoRespDTO resp = new MovimientoRespDTO();
        resp.id = mov.getId();
        resp.numero = mov.getNumero();
        resp.estado = mov.getEstado();
        // ocurridoEn -> confirmadoEn
        resp.ocurridoEn = mov.getConfirmadoEn();
        resp.usuarioId = mov.getUsuarioId();
        resp.lineas = mov.getLineas() != null ? mov.getLineas().stream().map(l -> {
            MovimientoCrearDTO.LineaDTO ld = new MovimientoCrearDTO.LineaDTO();
            ld.productoId = l.getProductoId();
            ld.cantidad = l.getCantidad();
            ld.nota = l.getNota();
            return ld;
        }).toList() : null;

        return resp;
    }
}
