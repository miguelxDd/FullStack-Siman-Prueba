package com.simanPrueba.fullstack_bakend.repositorio;

import com.simanPrueba.fullstack_bakend.domain.Kardex;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface KardexRepositorio extends JpaRepository<Kardex, Long>, JpaSpecificationExecutor<Kardex> {
    
    @Query("SELECT k FROM Kardex k WHERE k.producto.id = :productoId AND k.bodega.id = :bodegaId " +
           "ORDER BY k.fecha DESC, k.createdAt DESC LIMIT 1")
    Optional<Kardex> findUltimoByProductoBodega(@Param("productoId") Long productoId, 
                                                  @Param("bodegaId") Long bodegaId);
    
    @Query("SELECT k FROM Kardex k WHERE k.producto.id = :productoId AND k.bodega.id = :bodegaId " +
           "AND k.fecha BETWEEN :fechaInicio AND :fechaFin ORDER BY k.fecha ASC, k.createdAt ASC")
    List<Kardex> findByProductoBodegaAndFechaBetween(@Param("productoId") Long productoId,
                                                       @Param("bodegaId") Long bodegaId,
                                                       @Param("fechaInicio") Instant fechaInicio,
                                                       @Param("fechaFin") Instant fechaFin);
}
