package com.simanPrueba.fullstack_bakend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * DTO para consulta de Kardex de un producto en una bodega.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KardexDTO {
    
    private Long id;
    
    @NotNull
    private UUID movimientoId;
    
    private OffsetDateTime fecha;
    
    private String tipoMovimiento;
    
    private String referencia;
    
    private BigDecimal entradaCantidad;
    
    private BigDecimal salidaCantidad;
    
    private BigDecimal costoUnitario;
    
    private BigDecimal saldoCantidad;
    
    private BigDecimal saldoValor;
    
    private BigDecimal costoPromedioResultante;
    
    // Info del asiento contable (si existe)
    private Long asientoContableId;
    
    private String numeroAsiento;
    
    /**
     * DTO para respuesta de consulta de Kardex con filtros.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KardexResponseDTO {
        
        private Long productoId;
        
        private String productoNombre;
        
        private String productoCodigo;
        
        private Long bodegaId;
        
        private String bodegaNombre;
        
        private String bodegaCodigo;
        
        private OffsetDateTime fechaInicio;
        
        private OffsetDateTime fechaFin;
        
        private List<KardexDTO> movimientos;
        
        private BigDecimal saldoFinalCantidad;
        
        private BigDecimal saldoFinalValor;
        
        private BigDecimal costoPromedioFinal;
    }
}
