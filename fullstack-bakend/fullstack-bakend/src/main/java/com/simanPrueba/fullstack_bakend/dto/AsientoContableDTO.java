package com.simanPrueba.fullstack_bakend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * DTO para asientos contables.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsientoContableDTO {
    
    private Long id;
    
    private String numero;
    
    private OffsetDateTime fecha;
    
    private String descripcion;
    
    private String origen;
    
    private String estado;
    
    private String referencia;
    
    private Long movimientoId;
    
    private BigDecimal totalDebe;
    
    private BigDecimal totalHaber;
    
    private Boolean aplicaAsiento;
    
    private OffsetDateTime createdAt;
    
    private String createdBy;
    
    private OffsetDateTime updatedAt;
    
    private String updatedBy;
    
    // Líneas de detalle
    private List<LineaDetalleDTO> lineas;
    
    /**
     * DTO para líneas de detalle del asiento contable.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LineaDetalleDTO {
        
        private Long id;
        
        private String cuentaCodigo;
        
        private String cuentaNombre;
        
        private BigDecimal debe;
        
        private BigDecimal haber;
        
        private String descripcion;
    }
}
