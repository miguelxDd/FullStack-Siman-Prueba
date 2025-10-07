package com.simanPrueba.fullstack_bakend.entidad;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "idempotency_requests")
public class IdempotencyRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String clientRequestId;
    private String recurso;

    @Column(columnDefinition = "jsonb")
    private String respuesta;

    private OffsetDateTime creadoEn;

    @PrePersist
    public void pre() { this.creadoEn = OffsetDateTime.now(); }

    // getters / setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getClientRequestId() { return clientRequestId; }
    public void setClientRequestId(String clientRequestId) { this.clientRequestId = clientRequestId; }
    public String getRecurso() { return recurso; }
    public void setRecurso(String recurso) { this.recurso = recurso; }
    public String getRespuesta() { return respuesta; }
    public void setRespuesta(String respuesta) { this.respuesta = respuesta; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }
}
