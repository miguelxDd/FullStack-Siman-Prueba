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
import java.util.UUID;

/**
 * Entidad Movimiento - Inventario
 * Registro de movimientos con idempotencia
 */
@Entity
@Table(schema = "inventario", name = "movimiento",
        indexes = {
                @Index(name = "idx_movimiento_fecha", columnList = "fecha"),
                @Index(name = "idx_movimiento_producto", columnList = "producto_id"),
                @Index(name = "idx_movimiento_bodega", columnList = "bodega_id"),
                @Index(name = "idx_movimiento_tipo", columnList = "tipo"),
                @Index(name = "idx_movimiento_estado", columnList = "estado"),
                @Index(name = "idx_movimiento_idempotency", columnList = "idempotency_key", unique = true)
        })
@SQLDelete(sql = "UPDATE inventario.movimiento SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Movimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimiento tipo;

    @Column(nullable = false)
    private Instant fecha;

    @Column(length = 100)
    private String referencia;

    @Column(columnDefinition = "TEXT")
    private String observacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bodega_id", nullable = false)
    private Bodega bodega;

    @Column(nullable = false, precision = 18, scale = 6)
    private BigDecimal cantidad;

    @Column(nullable = false, precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal costoUnitario = BigDecimal.ZERO; // Costo al que entra/sale    @Column(name = "usuario_id")
    private Long usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoMovimiento estado = EstadoMovimiento.REGISTRADO;

    // Auditoría
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @CreatedBy
    @Column(name = "created_by", length = 100, updatable = false)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    // Anulación
    @Column(name = "anulado_at")
    private Instant anuladoAt;

    @Column(name = "anulado_by", length = 100)
    private String anuladoBy;

    @Column(name = "anulado_motivo", columnDefinition = "TEXT")
    private String anuladoMotivo;

    public enum TipoMovimiento {
        ENTRADA,      // Compra, devolución cliente
        SALIDA,       // Venta, consumo
        INICIAL,      // Inventario inicial
        AJUSTE_POS,   // Ajuste positivo (sobrante)
        AJUSTE_NEG,   // Ajuste negativo (faltante)
        TRANSFER      // Transferencia entre bodegas
    }

    public enum EstadoMovimiento {
        REGISTRADO,
        ANULADO
    }

    /**
     * Anular movimiento
     */
    public void anular(String motivo, String usuario) {
        if (this.estado == EstadoMovimiento.ANULADO) {
            throw new IllegalStateException("El movimiento ya está anulado");
        }
        this.estado = EstadoMovimiento.ANULADO;
        this.anuladoAt = Instant.now();
        this.anuladoBy = usuario;
        this.anuladoMotivo = motivo;
    }

    /**
     * Calcular valor total
     */
    public BigDecimal getValorTotal() {
        return cantidad.multiply(costoUnitario);
    }
}
