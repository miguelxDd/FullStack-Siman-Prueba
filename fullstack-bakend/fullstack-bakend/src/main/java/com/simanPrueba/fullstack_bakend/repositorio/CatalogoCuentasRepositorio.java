package com.simanPrueba.fullstack_bakend.repositorio;

import com.simanPrueba.fullstack_bakend.domain.CatalogoCuentas;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CatalogoCuentasRepositorio extends JpaRepository<CatalogoCuentas, Long> {
    
    @Query("SELECT c FROM CatalogoCuentas c WHERE c.codigo = :codigo AND c.deletedAt IS NULL")
    Optional<CatalogoCuentas> findByCodigo(String codigo);
}
