package com.simanPrueba.fullstack_bakend.servicio;

import com.simanPrueba.fullstack_bakend.application.dto.ProductoDTO;
import com.simanPrueba.fullstack_bakend.domain.Producto;
import com.simanPrueba.fullstack_bakend.repositorio.ProductoRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ProductoService {
    
    private final ProductoRepositorio productoRepo;
    
    @Transactional
    public ProductoDTO crear(ProductoDTO dto) {
        if (productoRepo.existsByCodigo(dto.getCodigo())) {
            throw new IllegalArgumentException("Ya existe un producto con código: " + dto.getCodigo());
        }
        
        Producto producto = Producto.builder()
                .codigo(dto.getCodigo())
                .nombre(dto.getNombre())
                .unidadMedida(dto.getUnidadMedida())
                .sku(dto.getSku())
                .estado(Producto.EstadoProducto.ACTIVO)
                .build();
        
        producto = productoRepo.save(producto);
        return toDTO(producto);
    }
    
    @Transactional
    public ProductoDTO actualizar(Long id, ProductoDTO dto) {
        Producto producto = productoRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        
        if (productoRepo.existsByCodigoAndIdNot(dto.getCodigo(), id)) {
            throw new IllegalArgumentException("Ya existe otro producto con código: " + dto.getCodigo());
        }
        
        producto.setCodigo(dto.getCodigo());
        producto.setNombre(dto.getNombre());
        producto.setUnidadMedida(dto.getUnidadMedida());
        producto.setSku(dto.getSku());
        
        producto = productoRepo.save(producto);
        return toDTO(producto);
    }
    
    @Transactional
    public void eliminar(Long id) {
        Producto producto = productoRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        productoRepo.delete(producto); // Soft delete por @SQLDelete
    }
    
    @Transactional
    public void restaurar(Long id) {
        // Restaurar requiere actualizar deleted_at a NULL directamente
        // En producción usaría query nativa o método custom
        throw new UnsupportedOperationException("Restauración no implementada en esta versión");
    }
    
    public Page<ProductoDTO> listar(Pageable pageable) {
        return productoRepo.findAll(pageable).map(this::toDTO);
    }
    
    public ProductoDTO obtenerPorId(Long id) {
        return productoRepo.findById(id)
                .map(this::toDTO)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
    }
    
    private ProductoDTO toDTO(Producto p) {
        return ProductoDTO.builder()
                .id(p.getId())
                .codigo(p.getCodigo())
                .nombre(p.getNombre())
                .unidadMedida(p.getUnidadMedida())
                .sku(p.getSku())
                .estado(p.getEstado().name())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .createdBy(p.getCreatedBy())
                .updatedBy(p.getUpdatedBy())
                .build();
    }
}
