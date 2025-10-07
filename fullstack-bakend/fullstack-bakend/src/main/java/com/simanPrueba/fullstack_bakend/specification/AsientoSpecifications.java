package com.simanPrueba.fullstack_bakend.specification;

import com.simanPrueba.fullstack_bakend.domain.Asiento;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Especificaciones JPA para consultas complejas de Asientos Contables.
 */
public class AsientoSpecifications {
    
    public static Specification<Asiento> origenEquals(Asiento.OrigenAsiento origen) {
        return (root, query, cb) -> {
            if (origen == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("origen"), origen);
        };
    }
    
    public static Specification<Asiento> estadoEquals(Asiento.EstadoAsiento estado) {
        return (root, query, cb) -> {
            if (estado == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("estado"), estado);
        };
    }
    
    public static Specification<Asiento> fechaDesde(Instant fechaDesde) {
        return (root, query, cb) -> {
            if (fechaDesde == null) {
                return cb.conjunction();
            }
            return cb.greaterThanOrEqualTo(root.get("fecha"), fechaDesde);
        };
    }
    
    public static Specification<Asiento> fechaHasta(Instant fechaHasta) {
        return (root, query, cb) -> {
            if (fechaHasta == null) {
                return cb.conjunction();
            }
            return cb.lessThanOrEqualTo(root.get("fecha"), fechaHasta);
        };
    }
    
    public static Specification<Asiento> glosaContains(String glosa) {
        return (root, query, cb) -> {
            if (glosa == null || glosa.isBlank()) {
                return cb.conjunction();
            }
            return cb.like(cb.lower(root.get("glosa")), "%" + glosa.toLowerCase() + "%");
        };
    }
    
    public static Specification<Asiento> notDeleted() {
        return (root, query, cb) -> cb.isNull(root.get("deletedAt"));
    }
    
    /**
     * Construcción dinámica con todos los filtros.
     */
    public static Specification<Asiento> buildDynamic(AsientoFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            
            if (filter.getOrigen() != null) {
                predicates.add(cb.equal(root.get("origen"), filter.getOrigen()));
            }
            
            if (filter.getEstado() != null) {
                predicates.add(cb.equal(root.get("estado"), filter.getEstado()));
            }
            
            if (filter.getFechaDesde() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fecha"), filter.getFechaDesde()));
            }
            
            if (filter.getFechaHasta() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fecha"), filter.getFechaHasta()));
            }
            
            if (filter.getGlosa() != null && !filter.getGlosa().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("glosa")), 
                                      "%" + filter.getGlosa().toLowerCase() + "%"));
            }
            
            // Solo asientos no eliminados
            predicates.add(cb.isNull(root.get("deletedAt")));
            
            // Orden por fecha descendente para usar índice
            if (query != null) {
                query.orderBy(cb.desc(root.get("fecha")));
            }
            
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
    
    /**
     * DTO para filtros de Asientos desde el frontend.
     */
    public static class AsientoFilter {
        private Asiento.OrigenAsiento origen;
        private Asiento.EstadoAsiento estado;
        private Instant fechaDesde;
        private Instant fechaHasta;
        private String glosa;
        
        // Getters y Setters
        public Asiento.OrigenAsiento getOrigen() { return origen; }
        public void setOrigen(Asiento.OrigenAsiento origen) { this.origen = origen; }
        
        public Asiento.EstadoAsiento getEstado() { return estado; }
        public void setEstado(Asiento.EstadoAsiento estado) { this.estado = estado; }
        
        public Instant getFechaDesde() { return fechaDesde; }
        public void setFechaDesde(Instant fechaDesde) { this.fechaDesde = fechaDesde; }
        
        public Instant getFechaHasta() { return fechaHasta; }
        public void setFechaHasta(Instant fechaHasta) { this.fechaHasta = fechaHasta; }
        
        public String getGlosa() { return glosa; }
        public void setGlosa(String glosa) { this.glosa = glosa; }
    }
}
