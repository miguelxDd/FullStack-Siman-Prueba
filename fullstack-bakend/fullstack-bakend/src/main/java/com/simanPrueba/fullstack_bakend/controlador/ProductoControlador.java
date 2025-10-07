package com.simanPrueba.fullstack_bakend.controlador;

import com.simanPrueba.fullstack_bakend.domain.Producto;
import com.simanPrueba.fullstack_bakend.servicio.ProductoServicio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
public class ProductoControlador {
    private final ProductoServicio productoServicio;
    // Constructor
    public ProductoControlador(ProductoServicio productoServicio) {
        this.productoServicio = productoServicio;
    }

    // TODO: Restaurar @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')") después de verificar roles
    @PostMapping
    public ResponseEntity<Producto> crearProducto(@RequestBody Producto producto) {
        return ResponseEntity.ok(productoServicio.crearProducto(producto));
    }

    // TODO: Restaurar @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')") después de verificar roles
    @GetMapping
    public ResponseEntity<Page<Producto>> obtenerTodos(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String order,
            @RequestParam(defaultValue = "false") boolean includeDeleted
    ) {
        try {
            List<Producto> productos = productoServicio.obtenerTodos();
            
            // Simular paginación simple (para un enfoque más eficiente, 
            // el servicio debería soportar paginación directamente)
            int totalElements = productos.size();
            int fromIndex = Math.min(page * size, totalElements);
            int toIndex = Math.min(fromIndex + size, totalElements);
            
            List<Producto> paginatedList = productos.subList(fromIndex, toIndex);
            
            PageRequest pageRequest = PageRequest.of(page, size, 
                Sort.by(order.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC, sort));
            Page<Producto> pageResult = new PageImpl<>(paginatedList, pageRequest, totalElements);
            
            return ResponseEntity.ok(pageResult);
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(null);
        }
    }

    // TODO: Restaurar @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')") después de verificar roles
    @GetMapping("/{id}")
    public ResponseEntity<Producto> obtenerPorId(@PathVariable Long id) {
        return productoServicio.obtenerPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // TODO: Restaurar @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')") después de verificar roles
    @PutMapping("/{id}")
    public ResponseEntity<Producto> actualizar(@PathVariable Long id, @RequestBody Producto producto) {
        return ResponseEntity.ok(productoServicio.actualizarProducto(id, producto));
    }

    // TODO: Restaurar @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')") después de verificar roles
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        try {
            productoServicio.eliminarProducto(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

}
