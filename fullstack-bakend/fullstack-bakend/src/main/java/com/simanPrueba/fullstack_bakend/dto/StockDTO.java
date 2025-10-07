package com.simanPrueba.fullstack_bakend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO para stock de producto en bodega.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockDTO {
    
    private Long id;
    
    @NotNull
    private Long productoId;
    
    private String productoCodigo;
    
    private String productoNombre;
    
    @NotNull
    private Long bodegaId;
    
    private String bodegaCodigo;
    
    private String bodegaNombre;
    
    private BigDecimal stockActual;
    
    @DecimalMin(value = "0.0", message = "El punto de reorden debe ser mayor o igual a 0")
    private BigDecimal puntoReorden;
    
    private BigDecimal stockMinimo;
    
    private BigDecimal stockMaximo;
    
    private BigDecimal costoPromedio;
    
    // Indicador de alerta
    private Boolean enAlerta;
    
    /**
     * DTO para filtros de stock.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StockFiltrosDTO {
        
        private Long productoId;
        
        private Long bodegaId;
        
        private BigDecimal stockMin;
        
        private BigDecimal stockMax;
        
        private Boolean soloAlertas;
    }
}
