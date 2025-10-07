package com.simanPrueba.fullstack_bakend.servicio;

import com.simanPrueba.fullstack_bakend.dto.KardexDTO;
import com.simanPrueba.fullstack_bakend.domain.Kardex;
import com.simanPrueba.fullstack_bakend.repositorio.KardexRepositorio;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Servicio para consultas de Kardex.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KardexService {
    
    private final KardexRepositorio kardexRepositorio;
    
    /**
     * Consultar kardex con filtros.
     */
    @Transactional(readOnly = true)
    public KardexDTO.KardexResponseDTO consultarKardex(
            Long productoId,
            Long bodegaId,
            OffsetDateTime fechaInicio,
            OffsetDateTime fechaFin,
            Pageable pageable) {
        
        log.info("[traceId presente] Consultando kardex - producto: {}, bodega: {}, fechas: {} a {}",
                productoId, bodegaId, fechaInicio, fechaFin);
        
        Specification<Kardex> spec = crearEspecificacion(productoId, bodegaId, fechaInicio, fechaFin);
        
        Page<Kardex> kardexPage = kardexRepositorio.findAll(spec, pageable);
        
        List<KardexDTO> movimientos = kardexPage.getContent().stream()
                .map(this::convertirADTO)
                .collect(Collectors.toList());
        
        // Calcular saldos finales (último registro)
        Kardex ultimoKardex = !kardexPage.isEmpty() ?
                kardexPage.getContent().get(kardexPage.getContent().size() - 1) : null;
        
        return KardexDTO.KardexResponseDTO.builder()
                .productoId(productoId)
                .bodegaId(bodegaId)
                .fechaInicio(fechaInicio)
                .fechaFin(fechaFin)
                .movimientos(movimientos)
                .saldoFinalCantidad(ultimoKardex != null ? ultimoKardex.getSaldoCantidad() : null)
                .saldoFinalValor(ultimoKardex != null ? ultimoKardex.getSaldoValor() : null)
                .costoPromedioFinal(ultimoKardex != null ? ultimoKardex.calcularCostoPromedioResultante() : null)
                .build();
    }
    
    private Specification<Kardex> crearEspecificacion(Long productoId, Long bodegaId,
                                                       OffsetDateTime fechaInicio, OffsetDateTime fechaFin) {
        return (root, query, cb) -> {
            var predicates = cb.conjunction();
            
            if (productoId != null) {
                predicates = cb.and(predicates, cb.equal(root.get("producto").get("id"), productoId));
            }
            
            if (bodegaId != null) {
                predicates = cb.and(predicates, cb.equal(root.get("bodega").get("id"), bodegaId));
            }
            
            if (fechaInicio != null) {
                predicates = cb.and(predicates, cb.greaterThanOrEqualTo(root.get("fecha"), fechaInicio));
            }
            
            if (fechaFin != null) {
                predicates = cb.and(predicates, cb.lessThanOrEqualTo(root.get("fecha"), fechaFin));
            }
            
            if (query != null) {
                query.orderBy(cb.asc(root.get("fecha")), cb.asc(root.get("createdAt")));
            }
            
            return predicates;
        };
    }
    
    /**
     * Convertir Kardex a DTO
     */
    private KardexDTO convertirADTO(Kardex kardex) {
        return KardexDTO.builder()
                .id(kardex.getId())
                .movimientoId(kardex.getMovimiento() != null ? kardex.getMovimiento().getId() : null)
                .fecha(kardex.getFecha() != null ? kardex.getFecha().atOffset(java.time.ZoneOffset.UTC) : null)
                .tipoMovimiento(kardex.getMovimiento() != null ? kardex.getMovimiento().getTipo().name() : null)
                .referencia(kardex.getMovimiento() != null ? kardex.getMovimiento().getReferencia() : null)
                .entradaCantidad(kardex.getCantidadIn())
                .salidaCantidad(kardex.getCantidadOut())
                .costoUnitario(kardex.getCostoUnitario())
                .saldoCantidad(kardex.getSaldoCantidad())
                .saldoValor(kardex.getSaldoValor())
                .costoPromedioResultante(kardex.calcularCostoPromedioResultante())
                .asientoContableId(null) // TODO: Agregar relación con asiento cuando se implemente
                .build();
    }
}
