package com.simanPrueba.fullstack_bakend.entidad;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * @deprecated Esta entidad es parte del sistema legacy de ventas. Sistema de ventas será rediseñado.
 */
@Deprecated
// @Entity // Comentado porque referencia entidad.Producto deprecada
// @Table(name = "detalle_ventas")
public class DetalleVenta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // @ManyToOne // Comentado - ya no es @Entity
    // @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;

    // @ManyToOne // Comentado - Producto ya no es @Entity
    // @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    private Integer cantidad;

    private BigDecimal subtotal;

    //getter y setter


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Venta getVenta() {
        return venta;
    }

    public void setVenta(Venta venta) {
        this.venta = venta;
    }

    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto producto) {
        this.producto = producto;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }
}
