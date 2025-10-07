package com.simanPrueba.fullstack_bakend.repositorio;

import com.simanPrueba.fullstack_bakend.entidad.MovimientoCab;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;
import java.util.Optional;

/**
 * @deprecated Repositorio legacy. Usar MovimientoRepositorio con domain.Movimiento
 */
@Deprecated
@NoRepositoryBean
public interface MovimientoCabRepositorio extends JpaRepository<MovimientoCab, Long> {
    Optional<MovimientoCab> findByClientRequestId(String clientRequestId);
}
