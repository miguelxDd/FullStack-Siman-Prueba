package com.simanPrueba.fullstack_bakend.controlador;

import com.simanPrueba.fullstack_bakend.application.dto.StockConsultaDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador REST para gestión de Stock
 * Endpoints: /api/stock
 */
@RestController
@RequestMapping("/api/stock")
public class StockControlador {

    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    /**
     * Listar stock con paginación, ordenamiento y filtros
     */
    @GetMapping
    // TODO: Restaurar @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')") después de verificar roles
    public ResponseEntity<Page<StockConsultaDTO>> listar(
            @RequestParam(defaultValue = "0") int first,
            @RequestParam(defaultValue = "10") int rows,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "id") String sortField,
            @RequestParam(defaultValue = "1") int sortOrder,
            @RequestParam(defaultValue = "false") boolean soloAlertas
    ) {
        try {
            if (jdbcTemplate != null) {
                // Calcular paginación
                int limit = rows;
                int offset = first;
                
                // Construir query con ordenamiento dinámico
                String orderDirection = sortOrder == -1 ? "DESC" : "ASC";
                
                // Query base con JOIN para obtener información completa
                String baseQuery = "SELECT " +
                    "pb.id, " +
                    "pb.producto_id, " +
                    "p.codigo as producto_codigo, " +
                    "p.nombre as producto_nombre, " +
                    "pb.bodega_id, " +
                    "b.codigo as bodega_codigo, " +
                    "b.nombre as bodega_nombre, " +
                    "pb.stock_actual, " +
                    "pb.punto_reorden " +
                    "FROM inventario.producto_bodega pb " +
                    "INNER JOIN inventario.producto p ON pb.producto_id = p.id " +
                    "INNER JOIN inventario.bodega b ON pb.bodega_id = b.id " +
                    "WHERE pb.deleted_at IS NULL " +
                    "AND p.estado = 'ACTIVO' " +
                    "AND b.estado = 'ACTIVO'";
                
                // Filtro para solo alertas (stock crítico)
                if (soloAlertas) {
                    baseQuery += " AND pb.stock_actual <= pb.punto_reorden";
                }
                
                // Contar total de registros
                String countQuery = "SELECT COUNT(*) FROM (" + baseQuery + ") as base";
                Integer total = jdbcTemplate.queryForObject(countQuery, Integer.class);
                
                // Query con paginación y ordenamiento
                String sql = baseQuery + 
                    " ORDER BY " + mapSortField(sortField) + " " + orderDirection +
                    " LIMIT ? OFFSET ?";
                
                List<StockConsultaDTO> stock = jdbcTemplate.query(sql, new Object[]{limit, offset}, (rs, rowNum) -> {
                    StockConsultaDTO dto = new StockConsultaDTO();
                    dto.setId(rs.getLong("id")); // ID único para React key
                    dto.setProductoId(rs.getLong("producto_id"));
                    dto.setProductoCodigo(rs.getString("producto_codigo"));
                    dto.setProductoNombre(rs.getString("producto_nombre"));
                    dto.setBodegaId(rs.getLong("bodega_id"));
                    dto.setBodegaCodigo(rs.getString("bodega_codigo"));
                    dto.setBodegaNombre(rs.getString("bodega_nombre"));
                    dto.setStockActual(rs.getBigDecimal("stock_actual"));
                    dto.setPuntoReorden(rs.getBigDecimal("punto_reorden"));
                    
                    // Determinar si es crítico
                    BigDecimal stockActual = rs.getBigDecimal("stock_actual");
                    BigDecimal puntoReorden = rs.getBigDecimal("punto_reorden");
                    dto.setCritico(stockActual.compareTo(puntoReorden) <= 0);
                    
                    // Por ahora, costo promedio en null (se puede calcular desde kardex después)
                    dto.setCostoPromedio(null);
                    
                    return dto;
                });
                
                PageRequest pageRequest = PageRequest.of(page, rows, 
                    Sort.by(sortOrder == -1 ? Sort.Direction.DESC : Sort.Direction.ASC, sortField));
                Page<StockConsultaDTO> pageResult = new PageImpl<>(stock, pageRequest, total != null ? total : 0);
                
                return ResponseEntity.ok(pageResult);
            }
        } catch (Exception ex) {
            System.err.println("❌ Error en StockControlador.listar:");
            ex.printStackTrace();
            return ResponseEntity.status(500).body(null);
        }

        // Fallback si no hay JdbcTemplate
        List<StockConsultaDTO> fallback = List.of();
        Page<StockConsultaDTO> pageResult = new PageImpl<>(fallback, PageRequest.of(page, rows), 0);
        return ResponseEntity.ok(pageResult);
    }

    /**
     * Obtener stock por producto y bodega
     */
    @GetMapping("/producto/{productoId}/bodega/{bodegaId}")
    // TODO: Restaurar @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')") después de verificar roles
    public ResponseEntity<StockConsultaDTO> obtenerStock(@PathVariable Long productoId, @PathVariable Long bodegaId) {
        if (jdbcTemplate == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            String query = "SELECT " +
                "pb.id, " +
                "pb.producto_id, " +
                "p.codigo as producto_codigo, " +
                "p.nombre as producto_nombre, " +
                "pb.bodega_id, " +
                "b.codigo as bodega_codigo, " +
                "b.nombre as bodega_nombre, " +
                "pb.stock_actual, " +
                "pb.punto_reorden " +
                "FROM inventario.producto_bodega pb " +
                "INNER JOIN inventario.producto p ON pb.producto_id = p.id " +
                "INNER JOIN inventario.bodega b ON pb.bodega_id = b.id " +
                "WHERE pb.producto_id = ? AND pb.bodega_id = ? AND pb.deleted_at IS NULL";
            
            StockConsultaDTO stock = jdbcTemplate.queryForObject(
                query,
                (rs, rowNum) -> {
                    StockConsultaDTO dto = new StockConsultaDTO();
                    dto.setId(rs.getLong("id")); // ID único para React key
                    dto.setProductoId(rs.getLong("producto_id"));
                    dto.setProductoCodigo(rs.getString("producto_codigo"));
                    dto.setProductoNombre(rs.getString("producto_nombre"));
                    dto.setBodegaId(rs.getLong("bodega_id"));
                    dto.setBodegaCodigo(rs.getString("bodega_codigo"));
                    dto.setBodegaNombre(rs.getString("bodega_nombre"));
                    dto.setStockActual(rs.getBigDecimal("stock_actual"));
                    dto.setPuntoReorden(rs.getBigDecimal("punto_reorden"));
                    
                    // Determinar si es crítico
                    BigDecimal stockActual = rs.getBigDecimal("stock_actual");
                    BigDecimal puntoReorden = rs.getBigDecimal("punto_reorden");
                    dto.setCritico(stockActual.compareTo(puntoReorden) <= 0);
                    
                    dto.setCostoPromedio(null);
                    
                    return dto;
                },
                productoId, bodegaId
            );
            
            return ResponseEntity.ok(stock);
        } catch (Exception ex) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Obtener resumen de alertas de stock
     */
    @GetMapping("/alertas")
    // TODO: Restaurar @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')") después de verificar roles
    public ResponseEntity<Map<String, Object>> obtenerAlertas() {
        if (jdbcTemplate == null) {
            return ResponseEntity.status(503).body(Map.of("error", "Base de datos no disponible"));
        }

        try {
            // Contar productos con stock crítico
            String queryAlertas = "SELECT COUNT(*) FROM inventario.producto_bodega pb " +
                "INNER JOIN inventario.producto p ON pb.producto_id = p.id " +
                "INNER JOIN inventario.bodega b ON pb.bodega_id = b.id " +
                "WHERE pb.deleted_at IS NULL " +
                "AND p.estado = 'ACTIVO' " +
                "AND b.estado = 'ACTIVO' " +
                "AND pb.stock_actual <= pb.punto_reorden";
            
            Integer alertas = jdbcTemplate.queryForObject(queryAlertas, Integer.class);
            
            // Contar total de productos en stock
            String queryTotal = "SELECT COUNT(*) FROM inventario.producto_bodega pb " +
                "INNER JOIN inventario.producto p ON pb.producto_id = p.id " +
                "INNER JOIN inventario.bodega b ON pb.bodega_id = b.id " +
                "WHERE pb.deleted_at IS NULL " +
                "AND p.estado = 'ACTIVO' " +
                "AND b.estado = 'ACTIVO'";
            
            Integer total = jdbcTemplate.queryForObject(queryTotal, Integer.class);
            
            Map<String, Object> response = new HashMap<>();
            response.put("alertas", alertas != null ? alertas : 0);
            response.put("total", total != null ? total : 0);
            response.put("porcentajeAlertas", total != null && total > 0 ? 
                Math.round((alertas.doubleValue() / total.doubleValue()) * 100.0) : 0);
            
            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", "Error al obtener alertas: " + ex.getMessage()));
        }
    }

    /**
     * Asignar producto a bodega con stock inicial
     */
    @PostMapping("/asignar")
    // TODO: Restaurar @PreAuthorize("hasRole('ADMIN')") después de verificar roles
    public ResponseEntity<Map<String, Object>> asignarProductoABodega(@RequestBody AsignacionStockRequest request) {
        System.out.println("🔍 Recibiendo solicitud de asignación:");
        System.out.println("  - Request completo: " + request);
        System.out.println("  - ProductoId: " + request.getProductoId());
        System.out.println("  - BodegaId: " + request.getBodegaId());
        System.out.println("  - StockInicial: " + request.getStockInicial());
        System.out.println("  - PuntoReorden: " + request.getPuntoReorden());
        
        if (jdbcTemplate == null) {
            return ResponseEntity.status(503).body(Map.of("error", "Base de datos no disponible"));
        }

        try {
            // Validar datos de entrada
            if (request.getProductoId() == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "El ID del producto es obligatorio"));
            }
            if (request.getBodegaId() == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "El ID de la bodega es obligatorio"));
            }
            // Verificar si el producto y bodega existen
            System.out.println("📊 Verificando existencia de producto ID: " + request.getProductoId());
            String checkProductQuery = "SELECT COUNT(*) FROM inventario.producto WHERE id = ? AND estado = 'ACTIVO'";
            Integer productExists = jdbcTemplate.queryForObject(checkProductQuery, Integer.class, request.getProductoId());
            System.out.println("  - Producto existe: " + productExists);
            
            if (productExists == null || productExists == 0) {
                return ResponseEntity.badRequest().body(Map.of("error", "El producto no existe o está inactivo"));
            }

            System.out.println("🏢 Verificando existencia de bodega ID: " + request.getBodegaId());
            String checkBodegaQuery = "SELECT COUNT(*) FROM inventario.bodega WHERE id = ? AND estado = 'ACTIVO'";
            Integer bodegaExists = jdbcTemplate.queryForObject(checkBodegaQuery, Integer.class, request.getBodegaId());
            System.out.println("  - Bodega existe: " + bodegaExists);
            
            if (bodegaExists == null || bodegaExists == 0) {
                return ResponseEntity.badRequest().body(Map.of("error", "La bodega no existe o está inactiva"));
            }

            // Verificar si ya existe la asignación
            String checkExistingQuery = "SELECT COUNT(*) FROM inventario.producto_bodega WHERE producto_id = ? AND bodega_id = ? AND deleted_at IS NULL";
            Integer existingAssignment = jdbcTemplate.queryForObject(checkExistingQuery, Integer.class, 
                request.getProductoId(), request.getBodegaId());

            if (existingAssignment != null && existingAssignment > 0) {
                return ResponseEntity.badRequest().body(Map.of("error", "El producto ya está asignado a esta bodega"));
            }

            // Crear la asignación
            String insertQuery = "INSERT INTO inventario.producto_bodega (producto_id, bodega_id, stock_actual, punto_reorden, created_at) " +
                                "VALUES (?, ?, ?, ?, NOW())";
            
            BigDecimal stockInicial = request.getStockInicial() != null ? request.getStockInicial() : BigDecimal.ZERO;
            BigDecimal puntoReorden = request.getPuntoReorden() != null ? request.getPuntoReorden() : BigDecimal.ZERO;
            
            jdbcTemplate.update(insertQuery, 
                request.getProductoId(), 
                request.getBodegaId(), 
                stockInicial, 
                puntoReorden);

            // Obtener el ID generado
            Long newId = jdbcTemplate.queryForObject("SELECT currval(pg_get_serial_sequence('inventario.producto_bodega', 'id'))", Long.class);

            Map<String, Object> response = new HashMap<>();
            response.put("id", newId);
            response.put("message", "Producto asignado a bodega exitosamente");
            response.put("stockInicial", stockInicial);
            response.put("puntoReorden", puntoReorden);

            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            System.err.println("❌ Error en asignarProductoABodega:");
            ex.printStackTrace();
            String errorMsg = ex.getMessage() != null ? ex.getMessage() : "Error desconocido";
            return ResponseEntity.status(500).body(Map.of("error", "Error al asignar producto: " + errorMsg));
        }
    }

    /**
     * Actualizar stock de un producto en una bodega
     */
    @PutMapping("/actualizar")
    // TODO: Restaurar @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')") después de verificar roles
    public ResponseEntity<Map<String, Object>> actualizarStock(@RequestBody ActualizacionStockRequest request) {
        if (jdbcTemplate == null) {
            return ResponseEntity.status(503).body(Map.of("error", "Base de datos no disponible"));
        }

        try {
            String updateQuery = "UPDATE inventario.producto_bodega SET stock_actual = ?, punto_reorden = ?, updated_at = NOW() " +
                                "WHERE producto_id = ? AND bodega_id = ? AND deleted_at IS NULL";

            int updated = jdbcTemplate.update(updateQuery,
                request.getStockActual(),
                request.getPuntoReorden(),
                request.getProductoId(),
                request.getBodegaId());

            if (updated == 0) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok(Map.of("message", "Stock actualizado exitosamente"));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", "Error al actualizar stock: " + ex.getMessage()));
        }
    }

    /**
     * Mapear nombres de campos del frontend a nombres de BD
     */
    private String mapSortField(String frontendField) {
        switch (frontendField) {
            case "productoCodigo": return "p.codigo";
            case "productoNombre": return "p.nombre";
            case "bodegaCodigo": return "b.codigo";
            case "bodegaNombre": return "b.nombre";
            case "stockActual": return "pb.stock_actual";
            case "puntoReorden": return "pb.punto_reorden";
            default: return "pb.id";
        }
    }

    // DTOs para las solicitudes
    public static class AsignacionStockRequest {
        private Long productoId;
        private Long bodegaId;
        private BigDecimal stockInicial;
        private BigDecimal puntoReorden;

        public AsignacionStockRequest() {}

        // Getters y setters
        public Long getProductoId() { return productoId; }
        public void setProductoId(Long productoId) { this.productoId = productoId; }
        
        public Long getBodegaId() { return bodegaId; }
        public void setBodegaId(Long bodegaId) { this.bodegaId = bodegaId; }
        
        public BigDecimal getStockInicial() { return stockInicial; }
        public void setStockInicial(BigDecimal stockInicial) { this.stockInicial = stockInicial; }
        
        public BigDecimal getPuntoReorden() { return puntoReorden; }
        public void setPuntoReorden(BigDecimal puntoReorden) { this.puntoReorden = puntoReorden; }

        @Override
        public String toString() {
            return "AsignacionStockRequest{" +
                "productoId=" + productoId +
                ", bodegaId=" + bodegaId +
                ", stockInicial=" + stockInicial +
                ", puntoReorden=" + puntoReorden +
                '}';
        }
    }

    public static class ActualizacionStockRequest {
        private Long productoId;
        private Long bodegaId;
        private BigDecimal stockActual;
        private BigDecimal puntoReorden;

        public ActualizacionStockRequest() {}

        // Getters y setters
        public Long getProductoId() { return productoId; }
        public void setProductoId(Long productoId) { this.productoId = productoId; }
        
        public Long getBodegaId() { return bodegaId; }
        public void setBodegaId(Long bodegaId) { this.bodegaId = bodegaId; }
        
        public BigDecimal getStockActual() { return stockActual; }
        public void setStockActual(BigDecimal stockActual) { this.stockActual = stockActual; }
        
        public BigDecimal getPuntoReorden() { return puntoReorden; }
        public void setPuntoReorden(BigDecimal puntoReorden) { this.puntoReorden = puntoReorden; }

        @Override
        public String toString() {
            return "ActualizacionStockRequest{" +
                "productoId=" + productoId +
                ", bodegaId=" + bodegaId +
                ", stockActual=" + stockActual +
                ", puntoReorden=" + puntoReorden +
                '}';
        }
    }
}