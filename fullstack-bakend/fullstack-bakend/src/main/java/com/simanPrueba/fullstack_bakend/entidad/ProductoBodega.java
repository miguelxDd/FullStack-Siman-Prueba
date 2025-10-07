package com.simanPrueba.fullstack_bakend.entidad;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * @deprecated Esta entidad es legacy. Usar com.simanPrueba.fullstack_bakend.domain.ProductoBodega
 * Entidad ProductoBodega - relación entre producto y bodega con stock.
 * Incluye auditoría completa.
 */
@Deprecated
// @Entity // Comentado para evitar conflicto con domain.ProductoBodega
// @Table(
//     name = "producto_bodega", 
//     schema = "inventario",
//     uniqueConstraints = @UniqueConstraint(columnNames = {"producto_id", "bodega_id"})
// )
@EntityListeners(AuditingEntityListener.class)
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductoBodega {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bodega_id", nullable = false)
    private Bodega bodega;
    
    @Builder.Default
    @Column(precision = 18, scale = 6, nullable = false, name = "stock_actual")
    private BigDecimal stockActual = BigDecimal.ZERO;
    
    @Builder.Default
    @Column(precision = 18, scale = 6, name = "punto_reorden")
    private BigDecimal puntoReorden = BigDecimal.ZERO;
    
    @Builder.Default
    @Column(precision = 18, scale = 6, name = "stock_minimo")
    private BigDecimal stockMinimo = BigDecimal.ZERO;
    
    @Builder.Default
    @Column(precision = 18, scale = 6, name = "stock_maximo")
    private BigDecimal stockMaximo = BigDecimal.ZERO;
    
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
