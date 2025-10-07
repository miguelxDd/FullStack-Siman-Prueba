package com.simanPrueba.fullstack_bakend.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KardexDTO {
    
    private Long id;
    private UUID movimientoId;
    private Long productoId;
    private String productoCodigo;
    private String productoNombre;
    private Long bodegaId;
    private String bodegaCodigo;
    private String bodegaNombre;
    private Instant fecha;
    private BigDecimal cantidadIn;
    private BigDecimal cantidadOut;
    private BigDecimal costoUnitario;
    private BigDecimal saldoCantidad;
    private BigDecimal saldoValor;
    private String metodoValoracion; // PROMEDIO, FIFO, LIFO
    private Instant createdAt;
}
