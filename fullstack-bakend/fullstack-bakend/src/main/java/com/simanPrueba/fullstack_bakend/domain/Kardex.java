package com.simanPrueba.fullstack_bakend.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Entidad Kardex - Inventario
 * Registro histórico de movimientos con saldos y valoración
 */
@Entity
@Table(schema = "inventario", name = "kardex",
        indexes = {
                @Index(name = "idx_kardex_movimiento", columnList = "movimiento_id"),
                @Index(name = "idx_kardex_producto_fecha", columnList = "producto_id,fecha"),
                @Index(name = "idx_kardex_bodega_fecha", columnList = "bodega_id,fecha"),
                @Index(name = "idx_kardex_producto_bodega", columnList = "producto_id,bodega_id")
        })
@SQLDelete(sql = "UPDATE inventario.kardex SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Kardex {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "movimiento_id", nullable = false)
    private Movimiento movimiento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bodega_id", nullable = false)
    private Bodega bodega;

    @Column(nullable = false)
    private Instant fecha;

    @Column(precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal cantidadIn = BigDecimal.ZERO; // NULL si es salida

    @Column(precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal cantidadOut = BigDecimal.ZERO; // NULL si es entrada

    @Column(nullable = false, precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal costoUnitario = BigDecimal.ZERO;

    @Column(nullable = false, precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal saldoCantidad = BigDecimal.ZERO; // Saldo resultante cantidad    @Column(nullable = false, precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal saldoValor = BigDecimal.ZERO; // Saldo resultante valor        @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private MetodoValoracion metodoValoracion = MetodoValoracion.PROMEDIO;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public enum MetodoValoracion {
        PROMEDIO, FIFO, LIFO
    }

    /**
     * Calcular costo promedio ponderado
     */
    public BigDecimal calcularCostoPromedioResultante() {
        if (saldoCantidad.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return saldoValor.divide(saldoCantidad, 6, java.math.RoundingMode.HALF_UP);
    }
}
