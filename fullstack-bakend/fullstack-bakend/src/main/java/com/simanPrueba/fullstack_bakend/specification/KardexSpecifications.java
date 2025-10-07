package com.simanPrueba.fullstack_bakend.specification;

import com.simanPrueba.fullstack_bakend.domain.Kardex;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Especificaciones JPA para consultas complejas de Kardex.
 * Permite construcción dinámica de queries con filtros del frontend.
 */
public class KardexSpecifications {
    
    /**
     * Filtro por producto.
     */
    public static Specification<Kardex> productoIdEquals(Long productoId) {
        return (root, query, cb) -> {
            if (productoId == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("producto").get("id"), productoId);
        };
    }
    
    /**
     * Filtro por bodega.
     */
    public static Specification<Kardex> bodegaIdEquals(Long bodegaId) {
        return (root, query, cb) -> {
            if (bodegaId == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("bodega").get("id"), bodegaId);
        };
    }
    
    /**
     * Filtro por rango de fechas (desde).
     */
    public static Specification<Kardex> fechaDesde(Instant fechaDesde) {
        return (root, query, cb) -> {
            if (fechaDesde == null) {
                return cb.conjunction();
            }
            return cb.greaterThanOrEqualTo(root.get("fecha"), fechaDesde);
        };
    }
    
    /**
     * Filtro por rango de fechas (hasta).
     */
    public static Specification<Kardex> fechaHasta(Instant fechaHasta) {
        return (root, query, cb) -> {
            if (fechaHasta == null) {
                return cb.conjunction();
            }
            return cb.lessThanOrEqualTo(root.get("fecha"), fechaHasta);
        };
    }
    
    /**
     * Filtro por tipo de movimiento.
     */
    public static Specification<Kardex> tipoMovimientoEquals(String tipoMovimiento) {
        return (root, query, cb) -> {
            if (tipoMovimiento == null || tipoMovimiento.isBlank()) {
                return cb.conjunction();
            }
            return cb.equal(root.get("movimiento").get("tipo"), tipoMovimiento);
        };
    }
    
    /**
     * Combina todos los filtros en una sola especificación.
     */
    public static Specification<Kardex> withFilters(Long productoId, Long bodegaId, 
                                                     Instant fechaDesde, Instant fechaHasta,
                                                     String tipoMovimiento) {
        return Specification.where(productoIdEquals(productoId))
                .and(bodegaIdEquals(bodegaId))
                .and(fechaDesde(fechaDesde))
                .and(fechaHasta(fechaHasta))
                .and(tipoMovimientoEquals(tipoMovimiento));
    }
    
    /**
     * Construcción dinámica con predicados (más flexible para filtros complejos del FE).
     */
    public static Specification<Kardex> buildDynamic(KardexFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            
            if (filter.getProductoId() != null) {
                predicates.add(cb.equal(root.get("producto").get("id"), filter.getProductoId()));
            }
            
            if (filter.getBodegaId() != null) {
                predicates.add(cb.equal(root.get("bodega").get("id"), filter.getBodegaId()));
            }
            
            if (filter.getFechaDesde() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fecha"), filter.getFechaDesde()));
            }
            
            if (filter.getFechaHasta() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fecha"), filter.getFechaHasta()));
            }
            
            if (filter.getTipoMovimiento() != null && !filter.getTipoMovimiento().isBlank()) {
                predicates.add(cb.equal(root.get("movimiento").get("tipo"), filter.getTipoMovimiento()));
            }
            
            // Orden por fecha descendente (para usar índice)
            if (query != null) {
                query.orderBy(cb.desc(root.get("fecha")));
            }
            
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
    
    /**
     * DTO para filtros de Kardex desde el frontend.
     */
    public static class KardexFilter {
        private Long productoId;
        private Long bodegaId;
        private Instant fechaDesde;
        private Instant fechaHasta;
        private String tipoMovimiento;
        
        // Getters y Setters
        public Long getProductoId() { return productoId; }
        public void setProductoId(Long productoId) { this.productoId = productoId; }
        
        public Long getBodegaId() { return bodegaId; }
        public void setBodegaId(Long bodegaId) { this.bodegaId = bodegaId; }
        
        public Instant getFechaDesde() { return fechaDesde; }
        public void setFechaDesde(Instant fechaDesde) { this.fechaDesde = fechaDesde; }
        
        public Instant getFechaHasta() { return fechaHasta; }
        public void setFechaHasta(Instant fechaHasta) { this.fechaHasta = fechaHasta; }
        
        public String getTipoMovimiento() { return tipoMovimiento; }
        public void setTipoMovimiento(String tipoMovimiento) { this.tipoMovimiento = tipoMovimiento; }
    }
}
