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
public class AsientoDetalleDTO {
    
    private Long id;
    private Integer ordenLinea;
    private Long cuentaId;
    private String cuentaCodigo;
    private String cuentaNombre;
    private BigDecimal montoDebe;
    private BigDecimal montoHaber;
    private String glosaDetalle;
}
