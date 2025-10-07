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

import java.time.Instant;

/**
 * Entidad Parametrización Contable.
 * Mapea a contabilidad.param_config
 * Define cómo mapear eventos de inventario a asientos contables
 */
@Entity
@Table(schema = "contabilidad", name = "param_config", indexes = {
        @Index(name = "idx_param_config_evento", columnList = "evento", unique = true),
        @Index(name = "idx_param_config_activa", columnList = "activa")
})
@SQLDelete(sql = "UPDATE contabilidad.param_config SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParamConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 50)
    private EventoInventario evento; // INICIAL, ENTRADA_COMPRA, SALIDA_VENTA, etc.

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuenta_debe_id")
    private CatalogoCuentas cuentaDebe; // Cuenta a debitar

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuenta_haber_id")
    private CatalogoCuentas cuentaHaber; // Cuenta a acreditar

    @Column(length = 500)
    private String glosaTemplate; // Template: "Inventario inicial {producto} bodega {bodega}"

    @Column(nullable = false)
    @Builder.Default
    private Boolean aplicaAsiento = true; // Si FALSE, no genera asiento (ej: TRANSFER)

    @Column(nullable = false)
    @Builder.Default
    private Boolean activa = true; // Si FALSE, regla desactivada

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

    @Column(length = 100)
    private String deletedBy;

    // Enum de eventos de inventario
    public enum EventoInventario {
        INICIAL,             // Inventario inicial
        ENTRADA_COMPRA,      // Entrada por compra
        ENTRADA_AJUSTE_POS,  // Ajuste positivo
        SALIDA_VENTA,        // Salida por venta
        SALIDA_CONSUMO,      // Salida por consumo interno
        SALIDA_AJUSTE_NEG,   // Ajuste negativo
        TRANSFER_OUT,        // Transferencia salida (no genera asiento)
        TRANSFER_IN          // Transferencia entrada (no genera asiento)
    }

    // Métodos de negocio
    public boolean estaActiva() {
        return activa && deletedAt == null;
    }

    public boolean debeGenerarAsiento() {
        return aplicaAsiento && estaActiva();
    }

    /**
     * Interpola la glosa con valores reales
     */
    public String generarGlosa(String producto, String bodega, String cantidad) {
        if (glosaTemplate == null) return evento.name();
        
        return glosaTemplate
                .replace("{producto}", producto)
                .replace("{bodega}", bodega)
                .replace("{cantidad}", cantidad);
    }

    @PreRemove
    private void preRemove() {
        if (deletedAt == null) {
            deletedAt = Instant.now();
        }
    }
}
