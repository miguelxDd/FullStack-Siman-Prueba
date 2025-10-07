package com.simanPrueba.fullstack_bakend.repositorio;

import com.simanPrueba.fullstack_bakend.domain.ProductoBodega;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProductoBodegaRepositorio extends JpaRepository<ProductoBodega, Long>, JpaSpecificationExecutor<ProductoBodega> {
    
    @Query("SELECT pb FROM ProductoBodega pb WHERE pb.producto.id = :productoId AND pb.bodega.id = :bodegaId AND pb.deletedAt IS NULL")
    Optional<ProductoBodega> findByProductoIdAndBodegaId(@Param("productoId") Long productoId, 
                                                           @Param("bodegaId") Long bodegaId);
    
    /**
     * Bloqueo pesimista para concurrencia (actualizaciones de stock)
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT pb FROM ProductoBodega pb WHERE pb.producto.id = :productoId AND pb.bodega.id = :bodegaId AND pb.deletedAt IS NULL")
    Optional<ProductoBodega> findByProductoIdAndBodegaIdForUpdate(@Param("productoId") Long productoId, 
                                                                    @Param("bodegaId") Long bodegaId);
    
    boolean existsByProductoIdAndBodegaId(Long productoId, Long bodegaId);
}
