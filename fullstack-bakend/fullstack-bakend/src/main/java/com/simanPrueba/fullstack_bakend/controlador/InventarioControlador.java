package com.simanPrueba.fullstack_bakend.controlador;

import com.simanPrueba.fullstack_bakend.dto.*;
import com.simanPrueba.fullstack_bakend.entidad.MovimientoCab;
import com.simanPrueba.fullstack_bakend.servicio.InventarioServicio;
import com.simanPrueba.fullstack_bakend.repositorio.MovimientoCabRepositorio;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.InetAddress;
import java.time.OffsetDateTime;

/**
 * @deprecated Controlador del sistema legacy de inventario. Usar MovimientoControlador con domain.Movimiento
 */
@Deprecated
// @RestController // Comentado - usa entidades legacy deprecadas
// @RequestMapping("/api/inventario")
public class InventarioControlador {

    private final MovimientoCabRepositorio movimientoCabRepositorio;
    private final InventarioServicio inventarioServicio;

    public InventarioControlador(MovimientoCabRepositorio movimientoCabRepositorio, InventarioServicio inventarioServicio) {
        this.movimientoCabRepositorio = movimientoCabRepositorio;
        this.inventarioServicio = inventarioServicio;
    }

    @PostMapping("/movimientos")
    @PreAuthorize("hasAuthority('INVENTARIO_OPERAR')")
    public ResponseEntity<RespuestaEstandar> crearMovimiento(@RequestBody MovimientoCrearDTO dto) {
        // Validaciones básicas
        if (dto.tipo == null || !(dto.tipo.equals("IN") || dto.tipo.equals("OUT") || dto.tipo.equals("ADJUST")))
            return ResponseEntity.badRequest().body(RespuestaEstandar.error("Tipo inválido. Debe ser IN, OUT o ADJUST."));
        if (dto.lineas == null || dto.lineas.isEmpty())
            return ResponseEntity.badRequest().body(RespuestaEstandar.error("Debe incluir al menos una línea en el movimiento."));
        if ("ADJUST".equals(dto.tipo) && (dto.motivo == null || dto.motivo.isBlank()))
            return ResponseEntity.badRequest().body(RespuestaEstandar.error("Motivo obligatorio para ajustes (ADJUST)."));

        MovimientoCab cab = new MovimientoCab();
        cab.setTipo(dto.tipo);
        cab.setRefDoc(dto.refDoc);
        cab.setBodegaId(dto.bodegaId);
        cab.setUbicacionId(dto.ubicacionId);
        cab.setMotivo(dto.motivo);
        cab.setEstado("BORRADOR");
        cab.setClientRequestId(dto.clientRequestId);
        // Generar número único del movimiento si no viene
        if (dto.clientRequestId == null || dto.clientRequestId.isBlank()) {
            // si no hay clientRequestId usamos timestamp para generar número
            cab.setNumero("M-" + System.currentTimeMillis());
        } else {
            // también generamos número basado en timestamp para asegurar no nulo
            cab.setNumero("M-" + System.currentTimeMillis());
        }
        cab.setCreadoEn(OffsetDateTime.now());
        // mapear lineas
        if (dto.lineas != null) {
            var listas = dto.lineas.stream().map(l -> {
                com.simanPrueba.fullstack_bakend.entidad.MovimientoLinea ml = new com.simanPrueba.fullstack_bakend.entidad.MovimientoLinea();
                ml.setProductoId(l.productoId);
                ml.setCantidad(l.cantidad);
                ml.setNota(l.nota);
                return ml;
            }).toList();
            cab.setLineas(listas);
        }

        movimientoCabRepositorio.save(cab);
        return ResponseEntity.ok(RespuestaEstandar.ok(new MovimientoRespDTO() {{ id = cab.getId(); estado = cab.getEstado(); numero = cab.getNumero(); ocurridoEn = cab.getCreadoEn(); }}));
    }

    @PostMapping("/movimientos/{id}/confirmar")
    @PreAuthorize("hasAuthority('INVENTARIO_OPERAR')")
    public ResponseEntity<RespuestaEstandar> confirmar(@PathVariable Long id, @RequestHeader(value = "X-Client-Device", required = false) String device) {
        try {
            Long usuarioId = 0L; // TODO: extraer del token (Authentication)
            MovimientoRespDTO resp = inventarioServicio.confirmarMovimiento(id, usuarioId, device);
            return ResponseEntity.ok(RespuestaEstandar.ok(resp));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(RespuestaEstandar.error(e.getMessage()));
        }
    }

    @GetMapping("/existencias")
    @PreAuthorize("hasAuthority('INVENTARIO_CONSULTAR')")
    public ResponseEntity<RespuestaEstandar> listarExistencias(ExistenciaFiltroDTO filtro) {
        // Implementación simplificada: devolver paginación del repositorio (no implementado aquí)
        return ResponseEntity.ok(RespuestaEstandar.ok("Listado de existencias no implementado aún"));
    }

    @GetMapping("/kardex")
    @PreAuthorize("hasAuthority('INVENTARIO_CONSULTAR')")
    public ResponseEntity<RespuestaEstandar> consultarKardex(KardexFiltroDTO filtro) {
        return ResponseEntity.ok(RespuestaEstandar.ok("Consulta de kardex no implementada aún"));
    }
}
