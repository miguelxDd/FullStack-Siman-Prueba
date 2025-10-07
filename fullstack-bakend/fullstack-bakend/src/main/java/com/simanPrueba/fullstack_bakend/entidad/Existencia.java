package com.simanPrueba.fullstack_bakend.entidad;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

/**
 * @deprecated Sistema legacy de inventario. Usar domain.ProductoBodega para stock
 */
@Deprecated
// @Entity // Comentado - reemplazado por domain.ProductoBodega
// @Table(name = "existencias")
public class Existencia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long productoId;

    private Long bodegaId;

    private Long ubicacionId;

    @Column(precision = 18, scale = 4)
    private java.math.BigDecimal qtyOnHand = java.math.BigDecimal.ZERO;

    @Column(precision = 18, scale = 4)
    private java.math.BigDecimal qtyReservada = java.math.BigDecimal.ZERO;

    private OffsetDateTime updatedAt;

    @PrePersist
    @PreUpdate
    public void pre() {
        this.updatedAt = OffsetDateTime.now();
    }

    // getters y setters
    // ...generated
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProductoId() { return productoId; }
    public void setProductoId(Long productoId) { this.productoId = productoId; }
    public Long getBodegaId() { return bodegaId; }
    public void setBodegaId(Long bodegaId) { this.bodegaId = bodegaId; }
    public Long getUbicacionId() { return ubicacionId; }
    public void setUbicacionId(Long ubicacionId) { this.ubicacionId = ubicacionId; }
    public java.math.BigDecimal getQtyOnHand() { return qtyOnHand; }
    public void setQtyOnHand(java.math.BigDecimal qtyOnHand) { this.qtyOnHand = qtyOnHand; }
    public java.math.BigDecimal getQtyReservada() { return qtyReservada; }
    public void setQtyReservada(java.math.BigDecimal qtyReservada) { this.qtyReservada = qtyReservada; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
