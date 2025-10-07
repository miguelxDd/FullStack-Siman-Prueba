package com.simanPrueba.fullstack_bakend.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Entidad ProductoBodega - Inventario
 * Stock por producto y bodega con punto de reorden
 */
@Entity
@Table(schema = "inventario", name = "producto_bodega",
        indexes = {
                @Index(name = "idx_producto_bodega_producto", columnList = "producto_id"),
                @Index(name = "idx_producto_bodega_bodega", columnList = "bodega_id")
        })
@SQLDelete(sql = "UPDATE inventario.producto_bodega SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductoBodega {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bodega_id", nullable = false)
    private Bodega bodega;

    @Column(nullable = false, precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal stockActual = BigDecimal.ZERO;    @Column(precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal puntoReorden = BigDecimal.ZERO;    // Auditoría
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @CreatedBy
    @Column(name = "created_by", length = 100, updatable = false)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    // Soft delete
    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "deleted_by", length = 100)
    private String deletedBy;

    @PreRemove
    public void preRemove() {
        this.deletedAt = Instant.now();
    }

    /**
     * Valida si el stock está en punto crítico
     */
    public boolean isCritico() {
        return stockActual.compareTo(puntoReorden) <= 0;
    }

    /**
     * Valida si hay stock suficiente para una operación
     */
    public boolean tieneStockSuficiente(BigDecimal cantidadRequerida) {
        return stockActual.compareTo(cantidadRequerida) >= 0;
    }
}
