package com.simanPrueba.fullstack_bakend.entidad;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;

/**
 * @deprecated Esta entidad es legacy. Usar com.simanPrueba.fullstack_bakend.domain.Bodega
 * Entidad Bodega/Almacén.
 * Incluye soft-delete y auditoría completa.
 */
@Deprecated
// @Entity // Comentado para evitar conflicto con domain.Bodega
// @Table(name = "bodega", schema = "inventario")
@EntityListeners(AuditingEntityListener.class)
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bodega {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false, length = 20)
    private String codigo;
    
    @Column(nullable = false, length = 100)
    private String nombre;
    
    @Column(length = 200)
    private String ubicacion;
    
    @Column(length = 100)
    private String responsable;
    
    @Builder.Default
    @Column(nullable = false)
    private Boolean activa = true;
    
    // Auditoría
    @CreatedDate
    @Column(nullable = false, updatable = false, name = "created_at")
    private OffsetDateTime createdAt;
    
    @CreatedBy
    @Column(nullable = false, updatable = false, length = 100, name = "created_by")
    private String createdBy;
    
    @LastModifiedDate
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;
    
    @LastModifiedBy
    @Column(length = 100, name = "updated_by")
    private String updatedBy;
    
    // Soft delete
    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;
    
    @Column(length = 100, name = "deleted_by")
    private String deletedBy;
}
