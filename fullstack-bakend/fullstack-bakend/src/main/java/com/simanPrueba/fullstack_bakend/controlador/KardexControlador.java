package com.simanPrueba.fullstack_bakend.controlador;

import com.simanPrueba.fullstack_bakend.dto.KardexDTO;
import com.simanPrueba.fullstack_bakend.servicio.KardexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;

/**
 * Controlador para consultas de Kardex.
 * Requiere roles: INV_ADMIN o INV_USER.
 */
@Slf4j
@RestController
@RequestMapping("/api/kardex")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class KardexControlador {
    
    private final KardexService kardexService;
    
    /**
     * GET /api/kardex
     * Consultar kardex con filtros.
     * Roles permitidos: INV_ADMIN, INV_USER
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('INV_ADMIN', 'INV_USER')")
    public ResponseEntity<KardexDTO.KardexResponseDTO> consultarKardex(
            @RequestParam(required = false) Long productoId,
            @RequestParam(required = false) Long bodegaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fechaFin,
            Pageable pageable) {
        
        log.info("GET /api/kardex - producto: {}, bodega: {}, fechas: {} a {}",
                productoId, bodegaId, fechaInicio, fechaFin);
        
        KardexDTO.KardexResponseDTO response = kardexService.consultarKardex(
                productoId, bodegaId, fechaInicio, fechaFin, pageable);
        
        return ResponseEntity.ok(response);
    }
}
