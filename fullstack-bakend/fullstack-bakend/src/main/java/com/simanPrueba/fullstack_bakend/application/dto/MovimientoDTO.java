package com.simanPrueba.fullstack_bakend.application.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MovimientoDTO {
    
    private UUID id;
    
    @NotNull(message = "El tipo de movimiento es obligatorio")
    @Pattern(regexp = "^(ENTRADA|SALIDA|INICIAL|AJUSTE_POS|AJUSTE_NEG|TRANSFER)$", 
             message = "Tipo debe ser: ENTRADA, SALIDA, INICIAL, AJUSTE_POS, AJUSTE_NEG, TRANSFER")
    private String tipo;
    
    @NotNull(message = "El ID del producto es obligatorio")
    private Long productoId;
    
    @NotNull(message = "El ID de la bodega es obligatorio")
    private Long bodegaId;
    
    private Long bodegaDestinoId; // Solo para TRANSFER
    
    @NotNull(message = "La cantidad es obligatoria")
    @DecimalMin(value = "0.000001", inclusive = true, message = "La cantidad debe ser mayor a 0")
    @Digits(integer = 15, fraction = 6, message = "Máximo 15 dígitos enteros y 6 decimales")
    private BigDecimal cantidad;
    
    @NotNull(message = "El costo unitario es obligatorio")
    @DecimalMin(value = "0.0", inclusive = true, message = "El costo unitario debe ser mayor o igual a 0")
    @Digits(integer = 15, fraction = 6, message = "Máximo 15 dígitos enteros y 6 decimales")
    private BigDecimal costoUnitario;
    
    @NotNull(message = "La fecha es obligatoria")
    private LocalDate fecha;
    
    @Size(max = 500, message = "La descripción no puede exceder 500 caracteres")
    private String descripcion;
    
    @Size(max = 100, message = "La referencia externa no puede exceder 100 caracteres")
    private String referenciaExterna;
    
    @Size(max = 100, message = "La clave de idempotencia no puede exceder 100 caracteres")
    private String idempotencyKey; // Cliente debe generarla (UUID recomendado)
    
    // Read-only
    private String estado;
    private Instant anuladoAt;
    private String anuladoBy;
    private String anuladoMotivo;
    private String productoCodigo;
    private String productoNombre;
    private String bodegaCodigo;
    private String bodegaNombre;
    private String bodegaDestinoCodigo;
    private String bodegaDestinoNombre;
    private Instant createdAt;
    private String createdBy;
}
