package com.simanPrueba.fullstack_bakend.entidad;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * @deprecated Sistema legacy de inventario. Usar domain.Movimiento
 */
@Deprecated
// @Entity // Comentado - reemplazado por domain.Movimiento
// @Table(name = "movimiento_cab")
public class MovimientoCab {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String numero;
    private String tipo;
    private String refDoc;
    private Long bodegaId;
    private Long ubicacionId;
    private String estado;
    private Long usuarioId;
    private String clientRequestId;
    private OffsetDateTime creadoEn;
    private OffsetDateTime confirmadoEn;
    private String motivo;

    // @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL) // Comentado - MovimientoLinea ya no es @Entity
    // @JoinColumn(name = "movimiento_id")
    private List<MovimientoLinea> lineas;

    // getters / setters
    // ...generated
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getRefDoc() { return refDoc; }
    public void setRefDoc(String refDoc) { this.refDoc = refDoc; }
    public Long getBodegaId() { return bodegaId; }
    public void setBodegaId(Long bodegaId) { this.bodegaId = bodegaId; }
    public Long getUbicacionId() { return ubicacionId; }
    public void setUbicacionId(Long ubicacionId) { this.ubicacionId = ubicacionId; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public String getClientRequestId() { return clientRequestId; }
    public void setClientRequestId(String clientRequestId) { this.clientRequestId = clientRequestId; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(OffsetDateTime creadoEn) { this.creadoEn = creadoEn; }
    public OffsetDateTime getConfirmadoEn() { return confirmadoEn; }
    public void setConfirmadoEn(OffsetDateTime confirmadoEn) { this.confirmadoEn = confirmadoEn; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public List<MovimientoLinea> getLineas() { return lineas; }
    public void setLineas(List<MovimientoLinea> lineas) { this.lineas = lineas; }
}
