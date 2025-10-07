package com.simanPrueba.fullstack_bakend.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsientoDTO {
    
    private Long id;
    private String numero;
    private LocalDate fecha;
    private String glosa;
    private String origen; // MANUAL, AUTOMATICO_INVENTARIO
    private BigDecimal totalDebe;
    private BigDecimal totalHaber;
    private String estado; // PENDIENTE, CONTABILIZADO, ANULADO
    private Instant contabilizadoAt;
    private String contabilizadoBy;
    private List<AsientoDetalleDTO> detalles;
    private Instant createdAt;
    private String createdBy;
}
