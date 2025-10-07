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
 * Entidad Catálogo de Cuentas Contables.
 * Mapea a contabilidad.catalogo_cuentas
 */
@Entity
@Table(schema = "contabilidad", name = "catalogo_cuentas", indexes = {
        @Index(name = "idx_catalogo_codigo", columnList = "codigo"),
        @Index(name = "idx_catalogo_padre", columnList = "cuenta_padre_id")
})
@SQLDelete(sql = "UPDATE contabilidad.catalogo_cuentas SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CatalogoCuentas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo; // Ej: "1105", "2101"

    @Column(nullable = false, length = 200)
    private String nombre;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuenta_padre_id")
    private CatalogoCuentas cuentaPadre; // Referencia jerárquica

    @Column(nullable = false)
    private Integer nivel; // Nivel jerárquico: 1 (Mayor), 2 (Sub-mayor), etc.

    @Column(nullable = false)
    @Builder.Default
    private Boolean aceptaMovimiento = false; // Solo cuentas de detalle aceptan movimientos

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Naturaleza naturaleza = Naturaleza.DEUDORA; // DEUDORA, ACREEDORA

    @Column(precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal saldo = BigDecimal.ZERO; // Saldo actual acumulado

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoCuenta estado = EstadoCuenta.ACTIVA;

    // Auditoría
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", columnDefinition = "TIMESTAMPTZ")
    private Instant updatedAt;

    @Column(name = "deleted_at", columnDefinition = "TIMESTAMPTZ")
    private Instant deletedAt;

    @CreatedBy
    @Column(name = "created_by", updatable = false, length = 100)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    @Column(name = "deleted_by", length = 100)
    private String deletedBy;

    // Enums
    public enum Naturaleza {
        DEUDORA,   // Activo, Gasto
        ACREEDORA  // Pasivo, Patrimonio, Ingreso
    }

    public enum EstadoCuenta {
        ACTIVA,
        INACTIVA
    }

    // Métodos de negocio
    public boolean esActiva() {
        return estado == EstadoCuenta.ACTIVA && deletedAt == null;
    }

    public boolean esHoja() {
        return aceptaMovimiento != null && aceptaMovimiento;
    }

    @PreRemove
    private void preRemove() {
        if (deletedAt == null) {
            deletedAt = Instant.now();
        }
    }
}
