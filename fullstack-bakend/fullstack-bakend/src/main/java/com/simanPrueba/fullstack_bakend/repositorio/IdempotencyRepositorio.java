package com.simanPrueba.fullstack_bakend.repositorio;

import com.simanPrueba.fullstack_bakend.entidad.IdempotencyRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface IdempotencyRepositorio extends JpaRepository<IdempotencyRequest, Long> {
    Optional<IdempotencyRequest> findByClientRequestIdAndRecurso(String clientRequestId, String recurso);
}
