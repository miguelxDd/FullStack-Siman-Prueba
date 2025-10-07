package com.simanPrueba.fullstack_bakend.controlador;

import com.simanPrueba.fullstack_bakend.application.dto.MovimientoDTO;
import com.simanPrueba.fullstack_bakend.domain.Movimiento;
import com.simanPrueba.fullstack_bakend.servicio.MovimientoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

/**
 * REST API para Movimientos de Inventario.
 * 
 * Endpoints:
 * - POST /api/existencias-iniciales
 * - POST /api/movimientos/entradas
 * - POST /api/movimientos/salidas
 * - POST /api/movimientos/transferencias
 * - DELETE /api/movimientos/{id}/anular
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class MovimientoControlador {
    
    private final MovimientoService movimientoService;
    
    @PostMapping("/existencias-iniciales")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UUID> registrarExistenciaInicial(@Valid @RequestBody MovimientoDTO dto,
                                                            Authentication auth) {
        
        Instant fecha = dto.getFecha().atStartOfDay(ZoneId.systemDefault()).toInstant();
        
        Movimiento mov = movimientoService.registrarExistenciaInicial(
                dto.getProductoId(),
                dto.getBodegaId(),
                dto.getCantidad(),
                dto.getCostoUnitario(),
                fecha,
                dto.getIdempotencyKey(),
                auth.getName()
        );
        
        return ResponseEntity.status(HttpStatus.CREATED).body(mov.getId());
    }
    
    @PostMapping("/movimientos/entradas")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public ResponseEntity<UUID> registrarEntrada(@Valid @RequestBody MovimientoDTO dto,
                                                  Authentication auth) {
        
        Instant fecha = dto.getFecha().atStartOfDay(ZoneId.systemDefault()).toInstant();
        
        Movimiento.TipoMovimiento tipo = "AJUSTE_POS".equals(dto.getTipo()) 
                ? Movimiento.TipoMovimiento.AJUSTE_POS 
                : Movimiento.TipoMovimiento.ENTRADA;
        
        Movimiento mov = movimientoService.registrarEntrada(
                dto.getProductoId(),
                dto.getBodegaId(),
                dto.getCantidad(),
                dto.getCostoUnitario(),
                fecha,
                dto.getDescripcion(),
                dto.getReferenciaExterna(),
                dto.getIdempotencyKey(),
                auth.getName(),
                tipo
        );
        
        return ResponseEntity.status(HttpStatus.CREATED).body(mov.getId());
    }
    
    @PostMapping("/movimientos/salidas")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public ResponseEntity<UUID> registrarSalida(@Valid @RequestBody MovimientoDTO dto,
                                                 Authentication auth) {
        
        Instant fecha = dto.getFecha().atStartOfDay(ZoneId.systemDefault()).toInstant();
        
        Movimiento.TipoMovimiento tipo = "AJUSTE_NEG".equals(dto.getTipo())
                ? Movimiento.TipoMovimiento.AJUSTE_NEG
                : Movimiento.TipoMovimiento.SALIDA;
        
        Movimiento mov = movimientoService.registrarSalida(
                dto.getProductoId(),
                dto.getBodegaId(),
                dto.getCantidad(),
                fecha,
                dto.getDescripcion(),
                dto.getReferenciaExterna(),
                dto.getIdempotencyKey(),
                auth.getName(),
                tipo
        );
        
        return ResponseEntity.status(HttpStatus.CREATED).body(mov.getId());
    }
    
    @PostMapping("/movimientos/transferencias")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public ResponseEntity<UUID> registrarTransferencia(@Valid @RequestBody MovimientoDTO dto,
                                                        Authentication auth) {
        
        if (dto.getBodegaDestinoId() == null) {
            throw new IllegalArgumentException("bodegaDestinoId es obligatorio para transferencias");
        }
        
        Instant fecha = dto.getFecha().atStartOfDay(ZoneId.systemDefault()).toInstant();
        
        UUID movId = movimientoService.registrarTransferencia(
                dto.getProductoId(),
                dto.getBodegaId(),
                dto.getBodegaDestinoId(),
                dto.getCantidad(),
                fecha,
                dto.getDescripcion(),
                dto.getIdempotencyKey(),
                auth.getName()
        );
        
        return ResponseEntity.status(HttpStatus.CREATED).body(movId);
    }
    
    @DeleteMapping("/movimientos/{id}/anular")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> anularMovimiento(@PathVariable UUID id,
                                                  @RequestParam String motivo,
                                                  Authentication auth) {
        
        movimientoService.anularMovimiento(id, motivo, auth.getName());
        return ResponseEntity.noContent().build();
    }
}
