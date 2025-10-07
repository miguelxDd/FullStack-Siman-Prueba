package com.simanPrueba.fullstack_bakend.controlador;

import com.simanPrueba.fullstack_bakend.application.dto.BodegaDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador REST para gestión de Bodegas
 * Endpoints: /api/bodegas
 */
@RestController
@RequestMapping("/api/bodegas")
public class BodegaControlador {

    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    /**
     * Listar bodegas con paginación, ordenamiento y filtros
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public ResponseEntity<Page<BodegaDTO>> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String order,
            @RequestParam(defaultValue = "false") boolean includeDeleted
    ) {
        try {
            if (jdbcTemplate != null) {
                // Construir query con ordenamiento dinámico
                String orderDirection = order.equalsIgnoreCase("desc") ? "DESC" : "ASC";
                
                // Detectar si existe la columna 'estado' o usar 'activo'
                boolean hasEstadoColumn = false;
                try {
                    jdbcTemplate.queryForObject("SELECT estado FROM inventario.bodegas LIMIT 1", String.class);
                    hasEstadoColumn = true;
                } catch (Exception e) {
                    // La columna 'estado' no existe, usar 'activo'
                }
                
                String whereClause = "";
                if (!includeDeleted) {
                    whereClause = hasEstadoColumn ? "WHERE estado = 'ACTIVO'" : "WHERE activo = true";
                }
                
                // Contar total de registros
                String countQuery = "SELECT COUNT(*) FROM inventario.bodegas " + whereClause;
                Integer total = jdbcTemplate.queryForObject(countQuery, Integer.class);
                
                // Obtener registros paginados - usar nombres reales de columnas
                // Consulta principal con paginación - adaptada a columnas disponibles
                String selectColumns = hasEstadoColumn 
                    ? "id, codigo, nombre, ubicacion, estado, created_at, updated_at, created_by, updated_by"
                    : "id, codigo, nombre, ubicacion, activo, fecha_creacion, fecha_actualizacion, usuario_creacion, usuario_actualizacion";
                    
                String sql = "SELECT " + selectColumns + " FROM inventario.bodegas " + whereClause +
                        " ORDER BY " + sortField + " " + orderDirection +
                        " LIMIT ? OFFSET ?";
                
                final boolean useEstado = hasEstadoColumn;
                List<BodegaDTO> bodegas = jdbcTemplate.query(sql, new Object[]{limit, offset},
                        (rs, rowNum) -> {
                            BodegaDTO dto = new BodegaDTO();
                            dto.setId(rs.getLong("id"));
                            dto.setCodigo(rs.getString("codigo"));
                            dto.setNombre(rs.getString("nombre"));
                            dto.setUbicacion(rs.getString("ubicacion"));
                            
                            // Adaptarse a la columna de estado disponible
                            if (useEstado) {
                                dto.setEstado(rs.getString("estado"));
                                dto.setFechaCreacion(rs.getTimestamp("created_at") != null ? 
                                    rs.getTimestamp("created_at").toLocalDateTime() : null);
                                dto.setFechaModificacion(rs.getTimestamp("updated_at") != null ? 
                                    rs.getTimestamp("updated_at").toLocalDateTime() : null);
                                String createdBy = rs.getString("created_by");
                                if (createdBy != null) {
                                    dto.setResponsable(createdBy);
                                }
                            } else {
                                dto.setActivo(rs.getBoolean("activo"));
                                dto.setFechaCreacion(rs.getTimestamp("fecha_creacion") != null ? 
                                    rs.getTimestamp("fecha_creacion").toLocalDateTime() : null);
                                dto.setFechaModificacion(rs.getTimestamp("fecha_actualizacion") != null ? 
                                    rs.getTimestamp("fecha_actualizacion").toLocalDateTime() : null);
                                String createdBy = rs.getString("usuario_creacion");
                                if (createdBy != null) {
                                    dto.setResponsable(createdBy);
                                }
                            }
                            
                            return dto;
                        });
                
                List<BodegaDTO> bodegas = jdbcTemplate.query(
                    query,
                    new Object[]{size, page * size},
                    (rs, rowNum) -> {
                        BodegaDTO dto = new BodegaDTO();
                        dto.setId(rs.getLong("id"));
                        dto.setCodigo(rs.getString("codigo"));
                        dto.setNombre(rs.getString("nombre"));
                        dto.setUbicacion(rs.getString("ubicacion"));
                        // La tabla usa "estado" como TEXT ("ACTIVO"/"INACTIVO")
                        String estado = rs.getString("estado");
                        dto.setActivo("ACTIVO".equalsIgnoreCase(estado));
                        // Mapear responsable desde created_by/updated_by
                        String createdBy = rs.getString("created_by");
                        String updatedBy = rs.getString("updated_by");
                        dto.setResponsable(updatedBy != null ? updatedBy : createdBy);
                        dto.setFechaCreacion(rs.getTimestamp("created_at") != null 
                            ? rs.getTimestamp("created_at").toLocalDateTime() 
                            : null);
                        dto.setFechaModificacion(rs.getTimestamp("updated_at") != null 
                            ? rs.getTimestamp("updated_at").toLocalDateTime() 
                            : null);
                        return dto;
                    }
                );
                
                PageRequest pageRequest = PageRequest.of(page, size, 
                    Sort.by(order.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC, sort));
                Page<BodegaDTO> pageResult = new PageImpl<>(bodegas, pageRequest, total != null ? total : 0);
                
                return ResponseEntity.ok(pageResult);
            }
        } catch (Exception ex) {
            System.err.println("❌ Error en BodegaControlador.listar:");
            ex.printStackTrace();
            return ResponseEntity.status(500).body(null);
        }

        // Fallback si no hay JdbcTemplate
        List<BodegaDTO> fallback = List.of();
        Page<BodegaDTO> pageResult = new PageImpl<>(fallback, PageRequest.of(page, size), 0);
        return ResponseEntity.ok(pageResult);
    }

    /**
     * Obtener bodega por ID
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public ResponseEntity<BodegaDTO> obtenerPorId(@PathVariable Long id) {
        if (jdbcTemplate == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            String query = "SELECT id, codigo, nombre, ubicacion, estado, created_at, updated_at, created_by, updated_by " +
                          "FROM inventario.bodegas WHERE id = ?";
            
            BodegaDTO bodega = jdbcTemplate.queryForObject(
                query,
                new Object[]{id},
                (rs, rowNum) -> {
                    BodegaDTO dto = new BodegaDTO();
                    dto.setId(rs.getLong("id"));
                    dto.setCodigo(rs.getString("codigo"));
                    dto.setNombre(rs.getString("nombre"));
                    dto.setUbicacion(rs.getString("ubicacion"));
                    String estado = rs.getString("estado");
                    dto.setActivo("ACTIVO".equalsIgnoreCase(estado));
                    String createdBy = rs.getString("created_by");
                    String updatedBy = rs.getString("updated_by");
                    dto.setResponsable(updatedBy != null ? updatedBy : createdBy);
                    dto.setFechaCreacion(rs.getTimestamp("created_at") != null 
                        ? rs.getTimestamp("created_at").toLocalDateTime() 
                        : null);
                    dto.setFechaModificacion(rs.getTimestamp("updated_at") != null 
                        ? rs.getTimestamp("updated_at").toLocalDateTime() 
                        : null);
                    return dto;
                }
            );
            
            return ResponseEntity.ok(bodega);
        } catch (Exception ex) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Crear nueva bodega
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> crear(@RequestBody BodegaDTO bodegaDTO) {
        if (jdbcTemplate == null) {
            return ResponseEntity.status(503).body(Map.of("error", "Base de datos no disponible"));
        }

        try {
            String codigo = bodegaDTO.getCodigo() != null ? bodegaDTO.getCodigo() : "BOD-" + System.currentTimeMillis();
            String nombre = bodegaDTO.getNombre();
            String ubicacion = bodegaDTO.getUbicacion() != null ? bodegaDTO.getUbicacion() : "";
            
            // Usar nombres reales de columnas: estado, created_at
            String query = "INSERT INTO inventario.bodegas (codigo, nombre, ubicacion, estado, created_at) " +
                          "VALUES (?, ?, ?, 'ACTIVO', NOW())";
            
            jdbcTemplate.update(query, codigo, nombre, ubicacion);
            
            // Obtener el ID generado (PostgreSQL usa currval)
            Long newId = jdbcTemplate.queryForObject("SELECT currval(pg_get_serial_sequence('inventario.bodegas', 'id'))", Long.class);
            
            Map<String, Object> response = new HashMap<>();
            response.put("id", newId);
            response.put("message", "Bodega creada exitosamente");
            
            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", "Error al crear bodega: " + ex.getMessage()));
        }
    }

    /**
     * Actualizar bodega existente
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> actualizar(@PathVariable Long id, @RequestBody BodegaDTO bodegaDTO) {
        if (jdbcTemplate == null) {
            return ResponseEntity.status(503).body(Map.of("error", "Base de datos no disponible"));
        }

        try {
            // Usar nombres reales de columnas
            String query = "UPDATE inventario.bodegas SET codigo = ?, nombre = ?, ubicacion = ?, updated_at = NOW() WHERE id = ?";
            
            int updated = jdbcTemplate.update(query,
                bodegaDTO.getCodigo(),
                bodegaDTO.getNombre(),
                bodegaDTO.getUbicacion(),
                id
            );
            
            if (updated == 0) {
                return ResponseEntity.notFound().build();
            }
            
            return ResponseEntity.ok(Map.of("message", "Bodega actualizada exitosamente"));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", "Error al actualizar bodega: " + ex.getMessage()));
        }
    }

    /**
     * Soft delete - Marcar bodega como inactiva
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> eliminar(@PathVariable Long id) {
        if (jdbcTemplate == null) {
            return ResponseEntity.status(503).body(Map.of("error", "Base de datos no disponible"));
        }

        try {
            String query = "UPDATE inventario.bodegas SET estado = 'INACTIVO', updated_at = NOW() WHERE id = ?";
            
            int updated = jdbcTemplate.update(query, id);
            
            if (updated == 0) {
                return ResponseEntity.notFound().build();
            }
            
            return ResponseEntity.ok(Map.of("message", "Bodega eliminada exitosamente"));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", "Error al eliminar bodega: " + ex.getMessage()));
        }
    }

    /**
     * Restaurar bodega eliminada (soft delete)
     */
    @PostMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> restaurar(@PathVariable Long id) {
        if (jdbcTemplate == null) {
            return ResponseEntity.status(503).body(Map.of("error", "Base de datos no disponible"));
        }

        try {
            String query = "UPDATE inventario.bodegas SET estado = 'ACTIVO', updated_at = NOW() WHERE id = ?";
            
            int updated = jdbcTemplate.update(query, id);
            
            if (updated == 0) {
                return ResponseEntity.notFound().build();
            }
            
            return ResponseEntity.ok(Map.of("message", "Bodega restaurada exitosamente"));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", "Error al restaurar bodega: " + ex.getMessage()));
        }
    }
}
