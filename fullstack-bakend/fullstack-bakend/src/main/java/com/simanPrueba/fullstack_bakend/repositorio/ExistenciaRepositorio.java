package com.simanPrueba.fullstack_bakend.repositorio;

import com.simanPrueba.fullstack_bakend.entidad.Existencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.NoRepositoryBean;

import jakarta.persistence.LockModeType;
import java.util.Optional;

/**
 * @deprecated Repositorio legacy. Usar ProductoBodegaRepositorio con domain.ProductoBodega
 */
@Deprecated
@NoRepositoryBean
public interface ExistenciaRepositorio extends JpaRepository<Existencia, Long> {
    Optional<Existencia> findByProductoIdAndBodegaIdAndUbicacionId(Long productoId, Long bodegaId, Long ubicacionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Existencia e where e.productoId = ?1 and e.bodegaId = ?2 and e.ubicacionId = ?3")
    Optional<Existencia> findForUpdate(Long productoId, Long bodegaId, Long ubicacionId);
}
