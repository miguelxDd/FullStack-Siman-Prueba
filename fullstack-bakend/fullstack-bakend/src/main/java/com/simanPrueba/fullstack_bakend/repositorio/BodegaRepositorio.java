package com.simanPrueba.fullstack_bakend.repositorio;

import com.simanPrueba.fullstack_bakend.domain.Bodega;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BodegaRepositorio extends JpaRepository<Bodega, Long>, JpaSpecificationExecutor<Bodega> {
    
    Optional<Bodega> findByCodigo(String codigo);
    
    boolean existsByCodigo(String codigo);
    
    boolean existsByCodigoAndIdNot(String codigo, Long id);
    
    @Query("SELECT b FROM Bodega b WHERE b.codigo = :codigo AND b.deletedAt IS NULL")
    Optional<Bodega> findByCodigoActivo(String codigo);
}
