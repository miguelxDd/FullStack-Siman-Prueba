package com.simanPrueba.fullstack_bakend.domain;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Entidad Detalle de Asiento Contable.
 * Mapea a contabilidad.asiento_detalle
 * No tiene soft-delete independiente (depende del asiento padre)
 */
@Entity
@Table(schema = "contabilidad", name = "asiento_detalle", indexes = {
        @Index(name = "idx_detalle_asiento", columnList = "asiento_id"),
        @Index(name = "idx_detalle_cuenta", columnList = "cuenta_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AsientoDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asiento_id", nullable = false)
    private Asiento asiento;

    @Column(nullable = false)
    private Integer ordenLinea; // Orden de la línea en el asiento

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_id", nullable = false)
    private CatalogoCuentas cuenta; // Cuenta contable afectada

    @Column(precision = 18, scale = 6)
    private BigDecimal montoDebe; // NULL si es crédito

    @Column(precision = 18, scale = 6)
    private BigDecimal montoHaber; // NULL si es débito

    @Column(length = 200)
    private String glosaDetalle; // Glosa específica de esta línea

    // Auditoría
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", columnDefinition = "TIMESTAMPTZ")
    private Instant updatedAt;

    @CreatedBy
    @Column(name = "created_by", updatable = false, length = 100)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    // Métodos de negocio
    public boolean esDebito() {
        return montoDebe != null && montoDebe.compareTo(BigDecimal.ZERO) > 0;
    }

    public boolean esCredito() {
        return montoHaber != null && montoHaber.compareTo(BigDecimal.ZERO) > 0;
    }

    public BigDecimal getMonto() {
        return esDebito() ? montoDebe : montoHaber;
    }

    /**
     * Validación: debe XOR haber (exclusivo)
     */
    @PrePersist
    @PreUpdate
    private void validarExclusividad() {
        boolean tieneDebe = montoDebe != null && montoDebe.compareTo(BigDecimal.ZERO) > 0;
        boolean tieneHaber = montoHaber != null && montoHaber.compareTo(BigDecimal.ZERO) > 0;
        
        if (tieneDebe && tieneHaber) {
            throw new IllegalStateException("Un detalle no puede tener DEBE y HABER al mismo tiempo");
        }
        if (!tieneDebe && !tieneHaber) {
            throw new IllegalStateException("Un detalle debe tener DEBE o HABER");
        }
    }
}
