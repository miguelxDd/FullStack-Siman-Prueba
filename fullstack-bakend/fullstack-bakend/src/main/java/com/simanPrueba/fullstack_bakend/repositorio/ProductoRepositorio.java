package com.simanPrueba.fullstack_bakend.repositorio;

import com.simanPrueba.fullstack_bakend.domain.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductoRepositorio extends JpaRepository<Producto, Long>, JpaSpecificationExecutor<Producto> {
    
    Optional<Producto> findByCodigo(String codigo);
    
    boolean existsByCodigo(String codigo);
    
    boolean existsByCodigoAndIdNot(String codigo, Long id);
    
    @Query("SELECT p FROM Producto p WHERE p.codigo = :codigo AND p.deletedAt IS NULL")
    Optional<Producto> findByCodigoActivo(String codigo);
    
    // Búsqueda por nombre (case insensitive)
    @Query("SELECT p FROM Producto p WHERE LOWER(p.nombre) LIKE LOWER(CONCAT('%', :q, '%')) AND p.deletedAt IS NULL")
    List<Producto> searchByNombreLike(@Param("q") String q);
}
