package com.simanPrueba.fullstack_bakend.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BodegaDTO {
    
    private Long id;
    
    @NotBlank(message = "El código es obligatorio")
    @Size(max = 50, message = "El código no puede exceder 50 caracteres")
    private String codigo;
    
    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede exceder 100 caracteres")
    private String nombre;
    
    @Size(max = 200, message = "La ubicación no puede exceder 200 caracteres")
    private String ubicacion;
    
    @Size(max = 100, message = "El responsable no puede exceder 100 caracteres")
    private String responsable;
    
    private Boolean activo;
    
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaModificacion;
    
    /**
     * Campo calculado para el frontend
     * @return "ACTIVA" si activo=true, "INACTIVA" si activo=false
     */
    @JsonProperty("estado")
    public String getEstado() {
        return activo != null && activo ? "ACTIVA" : "INACTIVA";
    }
    
    /**
     * Alias para fechaCreacion compatible con el frontend
     */
    @JsonProperty("createdAt")
    public LocalDateTime getCreatedAt() {
        return fechaCreacion;
    }
    
    /**
     * Alias para fechaModificacion compatible con el frontend
     */
    @JsonProperty("updatedAt")
    public LocalDateTime getUpdatedAt() {
        return fechaModificacion;
    }
}
