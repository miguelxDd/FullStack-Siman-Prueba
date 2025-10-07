package com.simanPrueba.fullstack_bakend.repositorio;

import com.simanPrueba.fullstack_bakend.domain.Movimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MovimientoRepositorio extends JpaRepository<Movimiento, UUID>, JpaSpecificationExecutor<Movimiento> {
    
    Optional<Movimiento> findByIdempotencyKey(String idempotencyKey);
    
    boolean existsByIdempotencyKey(String idempotencyKey);
    
    // Nota: @SQLRestriction en Movimiento ya filtra deleted_at IS NULL automáticamente
    @Query("SELECT m FROM Movimiento m WHERE m.producto.id = :productoId AND m.bodega.id = :bodegaId " +
           "AND m.fecha BETWEEN :fechaInicio AND :fechaFin ORDER BY m.fecha ASC, m.createdAt ASC")
    List<Movimiento> findByProductoBodegaAndFechaBetween(@Param("productoId") Long productoId,
                                                          @Param("bodegaId") Long bodegaId,
                                                          @Param("fechaInicio") LocalDate fechaInicio,
                                                          @Param("fechaFin") LocalDate fechaFin);
}
