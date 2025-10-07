package com.simanPrueba.fullstack_bakend.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockConsultaDTO {
    
    private Long id; // ID único para React key (producto_bodega.id)
    private Long productoId;
    private String productoCodigo;
    private String productoNombre;
    private Long bodegaId;
    private String bodegaCodigo;
    private String bodegaNombre;
    private BigDecimal stockActual;
    private BigDecimal puntoReorden;
    private boolean critico; // stockActual <= puntoReorden
    private BigDecimal costoPromedio; // Desde último kardex
}
