package com.simanPrueba.fullstack_bakend.repositorio;

import com.simanPrueba.fullstack_bakend.domain.ParamConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ParamConfigRepositorio extends JpaRepository<ParamConfig, Long> {
    
    @Query("SELECT p FROM ParamConfig p LEFT JOIN FETCH p.cuentaDebe LEFT JOIN FETCH p.cuentaHaber " +
           "WHERE p.evento = :evento AND p.activa = true AND p.deletedAt IS NULL")
    Optional<ParamConfig> findByEventoActivo(@Param("evento") ParamConfig.EventoInventario evento);
}
