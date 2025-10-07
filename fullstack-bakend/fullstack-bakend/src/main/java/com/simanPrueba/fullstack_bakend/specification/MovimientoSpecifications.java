package com.simanPrueba.fullstack_bakend.specification;

import com.simanPrueba.fullstack_bakend.domain.Movimiento;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Especificaciones JPA para consultas complejas de Movimientos.
 */
public class MovimientoSpecifications {
    
    public static Specification<Movimiento> productoIdEquals(Long productoId) {
        return (root, query, cb) -> {
            if (productoId == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("producto").get("id"), productoId);
        };
    }
    
    public static Specification<Movimiento> bodegaIdEquals(Long bodegaId) {
        return (root, query, cb) -> {
            if (bodegaId == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("bodega").get("id"), bodegaId);
        };
    }
    
    public static Specification<Movimiento> fechaDesde(Instant fechaDesde) {
        return (root, query, cb) -> {
            if (fechaDesde == null) {
                return cb.conjunction();
            }
            return cb.greaterThanOrEqualTo(root.get("fecha"), fechaDesde);
        };
    }
    
    public static Specification<Movimiento> fechaHasta(Instant fechaHasta) {
        return (root, query, cb) -> {
            if (fechaHasta == null) {
                return cb.conjunction();
            }
            return cb.lessThanOrEqualTo(root.get("fecha"), fechaHasta);
        };
    }
    
    public static Specification<Movimiento> tipoEquals(Movimiento.TipoMovimiento tipo) {
        return (root, query, cb) -> {
            if (tipo == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("tipo"), tipo);
        };
    }
    
    public static Specification<Movimiento> estadoEquals(Movimiento.EstadoMovimiento estado) {
        return (root, query, cb) -> {
            if (estado == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("estado"), estado);
        };
    }
    
    public static Specification<Movimiento> notDeleted() {
        return (root, query, cb) -> cb.isNull(root.get("deletedAt"));
    }
    
    public static Specification<Movimiento> includeDeleted(boolean includeDeleted) {
        return (root, query, cb) -> {
            if (includeDeleted) {
                return cb.conjunction();
            }
            return cb.isNull(root.get("deletedAt"));
        };
    }
    
    /**
     * Construcción dinámica con todos los filtros.
     */
    public static Specification<Movimiento> buildDynamic(MovimientoFilter filter) {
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
            
            if (filter.getTipo() != null) {
                predicates.add(cb.equal(root.get("tipo"), filter.getTipo()));
            }
            
            if (filter.getEstado() != null) {
                predicates.add(cb.equal(root.get("estado"), filter.getEstado()));
            }
            
            if (!filter.isIncludeDeleted()) {
                predicates.add(cb.isNull(root.get("deletedAt")));
            }
            
            // Orden por fecha descendente para usar índice
            if (query != null) {
                query.orderBy(cb.desc(root.get("fecha")));
            }
            
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
    
    /**
     * DTO para filtros de Movimientos desde el frontend.
     */
    public static class MovimientoFilter {
        private Long productoId;
        private Long bodegaId;
        private Instant fechaDesde;
        private Instant fechaHasta;
        private Movimiento.TipoMovimiento tipo;
        private Movimiento.EstadoMovimiento estado;
        private boolean includeDeleted = false;
        
        // Getters y Setters
        public Long getProductoId() { return productoId; }
        public void setProductoId(Long productoId) { this.productoId = productoId; }
        
        public Long getBodegaId() { return bodegaId; }
        public void setBodegaId(Long bodegaId) { this.bodegaId = bodegaId; }
        
        public Instant getFechaDesde() { return fechaDesde; }
        public void setFechaDesde(Instant fechaDesde) { this.fechaDesde = fechaDesde; }
        
        public Instant getFechaHasta() { return fechaHasta; }
        public void setFechaHasta(Instant fechaHasta) { this.fechaHasta = fechaHasta; }
        
        public Movimiento.TipoMovimiento getTipo() { return tipo; }
        public void setTipo(Movimiento.TipoMovimiento tipo) { this.tipo = tipo; }
        
        public Movimiento.EstadoMovimiento getEstado() { return estado; }
        public void setEstado(Movimiento.EstadoMovimiento estado) { this.estado = estado; }
        
        public boolean isIncludeDeleted() { return includeDeleted; }
        public void setIncludeDeleted(boolean includeDeleted) { this.includeDeleted = includeDeleted; }
    }
}
