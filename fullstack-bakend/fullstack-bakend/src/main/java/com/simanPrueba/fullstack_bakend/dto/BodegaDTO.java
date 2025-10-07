package com.simanPrueba.fullstack_bakend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * DTO para bodega/almacén.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BodegaDTO {
    
    private Long id;
    
    @NotBlank(message = "El código es obligatorio")
    @Pattern(regexp = "^[A-Z0-9-]+$", message = "Solo mayúsculas, números y guiones")
    @Size(max = 20)
    private String codigo;
    
    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100)
    private String nombre;
    
    @Size(max = 200)
    private String ubicacion;
    
    @Size(max = 100)
    private String responsable;
    
    private Boolean activa;
    
    private OffsetDateTime createdAt;
    
    private String createdBy;
    
    private OffsetDateTime updatedAt;
    
    private String updatedBy;
    
    private OffsetDateTime deletedAt;
    
    private String deletedBy;
}
