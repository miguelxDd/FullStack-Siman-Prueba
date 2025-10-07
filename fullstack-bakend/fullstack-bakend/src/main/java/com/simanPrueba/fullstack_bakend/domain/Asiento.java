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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad Asiento Contable.
 * Mapea a contabilidad.asiento
 */
@Entity
@Table(schema = "contabilidad", name = "asiento", indexes = {
        @Index(name = "idx_asiento_numero", columnList = "numero"),
        @Index(name = "idx_asiento_fecha", columnList = "fecha"),
        @Index(name = "idx_asiento_estado", columnList = "estado")
})
@SQLDelete(sql = "UPDATE contabilidad.asiento SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Asiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String numero; // Generado por generar_numero_asiento()

    @Column(nullable = false)
    private LocalDate fecha; // Fecha del asiento

    @Column(length = 500)
    private String glosa; // Descripción del asiento

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private OrigenAsiento origen = OrigenAsiento.MANUAL; // MANUAL, AUTOMATICO_INVENTARIO

    @Column(nullable = false, precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal totalDebe = BigDecimal.ZERO;

    @Column(nullable = false, precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal totalHaber = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoAsiento estado = EstadoAsiento.PENDIENTE;

    @Column(columnDefinition = "TIMESTAMPTZ")
    private Instant contabilizadoAt; // Fecha de contabilización

    @Column(length = 100)
    private String contabilizadoBy; // Usuario que contabilizó

    // Relación con detalles
    @OneToMany(mappedBy = "asiento", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<AsientoDetalle> detalles = new ArrayList<>();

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

    // Enums
    public enum OrigenAsiento {
        MANUAL,
        AUTOMATICO_INVENTARIO,
        AUTOMATICO_VENTAS,
        AUTOMATICO_COMPRAS
    }

    public enum EstadoAsiento {
        PENDIENTE,      // Creado pero no contabilizado
        CONTABILIZADO,  // Contabilizado y afecta saldos
        ANULADO         // Anulado (no afecta saldos)
    }

    // Métodos de negocio
    public void agregarDetalle(AsientoDetalle detalle) {
        detalles.add(detalle);
        detalle.setAsiento(this);
        recalcularTotales();
    }

    public void recalcularTotales() {
        totalDebe = detalles.stream()
                .map(d -> d.getMontoDebe() != null ? d.getMontoDebe() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        totalHaber = detalles.stream()
                .map(d -> d.getMontoHaber() != null ? d.getMontoHaber() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean estaBalanceado() {
        return totalDebe.compareTo(totalHaber) == 0;
    }

    public void contabilizar(String usuario) {
        if (!estaBalanceado()) {
            throw new IllegalStateException("No se puede contabilizar un asiento desbalanceado");
        }
        if (estado == EstadoAsiento.CONTABILIZADO) {
            throw new IllegalStateException("El asiento ya está contabilizado");
        }
        
        this.estado = EstadoAsiento.CONTABILIZADO;
        this.contabilizadoAt = Instant.now();
        this.contabilizadoBy = usuario;
    }

    public void anular(String usuario, String motivo) {
        if (estado != EstadoAsiento.CONTABILIZADO) {
            throw new IllegalStateException("Solo se pueden anular asientos contabilizados");
        }
        
        this.estado = EstadoAsiento.ANULADO;
        // Idealmente se crearía un asiento reverso automático
    }

    @PreRemove
    private void preRemove() {
        if (deletedAt == null) {
            deletedAt = Instant.now();
        }
    }
}
