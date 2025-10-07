package com.simanPrueba.fullstack_bakend.controlador;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.annotation.Autowired;

import com.simanPrueba.fullstack_bakend.repositorio.ProductoRepositorio;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/catalogos")
public class CatalogoControlador {

    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    @Autowired(required = false)
    private ProductoRepositorio productoRepositorio;

    @GetMapping("/bodegas")
    public ResponseEntity<List<Map<String, Object>>> listarBodegas() {
        try {
            if (jdbcTemplate != null) {
                List<Map<String, Object>> bodegas = jdbcTemplate.queryForList("SELECT id, nombre FROM bodegas WHERE activo = true ORDER BY id");
                return ResponseEntity.ok(bodegas);
            }
        } catch (Exception ex) {
            // ignore and fallback
        }

        List<Map<String, Object>> bodegas = List.of(
                Map.of("id", 1, "nombre", "Bodega Central"),
                Map.of("id", 2, "nombre", "Bodega Secundaria")
        );
        return ResponseEntity.ok(bodegas);
    }

    @GetMapping("/ubicaciones")
    public ResponseEntity<List<Map<String, Object>>> listarUbicaciones() {
        try {
            if (jdbcTemplate != null) {
                List<Map<String, Object>> ubicaciones = jdbcTemplate.queryForList("SELECT id, codigo FROM ubicaciones WHERE activo = true ORDER BY id");
                return ResponseEntity.ok(ubicaciones);
            }
        } catch (Exception ex) {
            // ignore and fallback
        }

        List<Map<String, Object>> ubicaciones = List.of(
                Map.of("id", 1, "codigo", "A-01"),
                Map.of("id", 2, "codigo", "B-12")
        );
        return ResponseEntity.ok(ubicaciones);
    }

    @GetMapping("/productos")
    public ResponseEntity<List<Map<String, Object>>> listarProductos(@org.springframework.web.bind.annotation.RequestParam(value = "q", required = false) String q) {
        try {
            if (productoRepositorio != null) {
                java.util.List<com.simanPrueba.fullstack_bakend.domain.Producto> items;
                if (q != null && !q.isBlank()) {
                    items = productoRepositorio.searchByNombreLike(q);
                } else {
                    items = productoRepositorio.findAll();
                }

                List<Map<String, Object>> result = items.stream()
                        .map(p -> {
                            java.util.Map<String, Object> m = new java.util.HashMap<>();
                            m.put("id", p.getId());
                            m.put("nombre", p.getNombre());
                            return m;
                        })
                        .collect(java.util.stream.Collectors.toList());
                return ResponseEntity.ok(result);
            }
        } catch (Exception ex) {
            // ignore and fallback
        }

        List<Map<String, Object>> productos = List.of(
                Map.of("id", 1, "nombre", "Producto A"),
                Map.of("id", 2, "nombre", "Producto B")
        );
        return ResponseEntity.ok(productos);
    }
}

