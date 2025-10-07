package com.simanPrueba.fullstack_bakend.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsignacionProductoBodegaDTO {
    
    private Long id;
    
    @NotNull(message = "El ID del producto es obligatorio")
    private Long productoId;
    
    @NotNull(message = "El ID de la bodega es obligatorio")
    private Long bodegaId;
    
    @NotNull(message = "El punto de reorden es obligatorio")
    @DecimalMin(value = "0.0", inclusive = true, message = "El punto de reorden debe ser mayor o igual a 0")
    private BigDecimal puntoReorden;
    
    private BigDecimal stockActual; // Read-only
    private String productoCodigo; // Read-only
    private String productoNombre; // Read-only
    private String bodegaCodigo; // Read-only
    private String bodegaNombre; // Read-only
}
