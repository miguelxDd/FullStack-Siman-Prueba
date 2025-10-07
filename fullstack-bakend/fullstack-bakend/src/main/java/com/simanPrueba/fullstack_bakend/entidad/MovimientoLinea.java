package com.simanPrueba.fullstack_bakend.entidad;

import jakarta.persistence.*;

/**
 * @deprecated Sistema legacy de inventario. Las líneas ahora se manejan en domain.Movimiento
 */
@Deprecated
// @Entity // Comentado - reemplazado por domain.Movimiento
// @Table(name = "movimiento_linea")
public class MovimientoLinea {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long productoId;

    @Column(precision = 18, scale = 4)
    private java.math.BigDecimal cantidad;

    private String nota;

    // getters / setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProductoId() { return productoId; }
    public void setProductoId(Long productoId) { this.productoId = productoId; }
    public java.math.BigDecimal getCantidad() { return cantidad; }
    public void setCantidad(java.math.BigDecimal cantidad) { this.cantidad = cantidad; }
    public String getNota() { return nota; }
    public void setNota(String nota) { this.nota = nota; }
}
