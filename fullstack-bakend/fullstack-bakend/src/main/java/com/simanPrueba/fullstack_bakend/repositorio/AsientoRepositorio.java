package com.simanPrueba.fullstack_bakend.repositorio;

import com.simanPrueba.fullstack_bakend.domain.Asiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AsientoRepositorio extends JpaRepository<Asiento, Long>, JpaSpecificationExecutor<Asiento> {
    
    @Query("SELECT a FROM Asiento a LEFT JOIN FETCH a.detalles WHERE a.id = :id AND a.deletedAt IS NULL")
    Optional<Asiento> findByIdWithDetalles(Long id);
    
    @Query("SELECT COALESCE(MAX(CAST(SUBSTRING(a.numero, 6) AS int)), 0) FROM Asiento a WHERE a.numero LIKE CONCAT(:year, '-%')")
    Integer findUltimoNumeroByYear(String year);
}
