package com.simanPrueba.fullstack_bakend.entidad;

import jakarta.persistence.*;
import java.time.OffsetDateTime;


public class Kardex {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private OffsetDateTime ocurridoEn;
    private Long movimientoId;
    private String docRef;
    private Long usuarioId;
    private Long productoId;
    private Long bodegaId;
    private Long ubicacionId;

    @Column(precision = 18, scale = 4)
    private java.math.BigDecimal cambio;

    @Column(precision = 18, scale = 4)
    private java.math.BigDecimal qtyBefore;

    @Column(precision = 18, scale = 4)
    private java.math.BigDecimal qtyAfter;

    private String deviceInfo; // simple JSON o string

    @PrePersist
    public void pre() { this.ocurridoEn = OffsetDateTime.now(); }

    // getters / setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public OffsetDateTime getOcurridoEn() { return ocurridoEn; }
    public void setOcurridoEn(OffsetDateTime ocurridoEn) { this.ocurridoEn = ocurridoEn; }
    public Long getMovimientoId() { return movimientoId; }
    public void setMovimientoId(Long movimientoId) { this.movimientoId = movimientoId; }
    public String getDocRef() { return docRef; }
    public void setDocRef(String docRef) { this.docRef = docRef; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public Long getProductoId() { return productoId; }
    public void setProductoId(Long productoId) { this.productoId = productoId; }
    public Long getBodegaId() { return bodegaId; }
    public void setBodegaId(Long bodegaId) { this.bodegaId = bodegaId; }
    public Long getUbicacionId() { return ubicacionId; }
    public void setUbicacionId(Long ubicacionId) { this.ubicacionId = ubicacionId; }
    public java.math.BigDecimal getCambio() { return cambio; }
    public void setCambio(java.math.BigDecimal cambio) { this.cambio = cambio; }
    public java.math.BigDecimal getQtyBefore() { return qtyBefore; }
    public void setQtyBefore(java.math.BigDecimal qtyBefore) { this.qtyBefore = qtyBefore; }
    public java.math.BigDecimal getQtyAfter() { return qtyAfter; }
    public void setQtyAfter(java.math.BigDecimal qtyAfter) { this.qtyAfter = qtyAfter; }
    public String getDeviceInfo() { return deviceInfo; }
    public void setDeviceInfo(String deviceInfo) { this.deviceInfo = deviceInfo; }
}
