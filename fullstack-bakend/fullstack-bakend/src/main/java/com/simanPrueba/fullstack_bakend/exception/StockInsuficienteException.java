package com.simanPrueba.fullstack_bakend.exception;

/**
 * Excepción cuando no hay stock suficiente para una operación
 */
public class StockInsuficienteException extends RuntimeException {
    
    private final Long productoId;
    private final Long bodegaId;
    private final java.math.BigDecimal stockDisponible;
    private final java.math.BigDecimal cantidadRequerida;
    
    public StockInsuficienteException(Long productoId, Long bodegaId,
                                      java.math.BigDecimal stockDisponible,
                                      java.math.BigDecimal cantidadRequerida) {
        super(String.format("Stock insuficiente. Disponible: %s, Requerido: %s (Producto ID: %d, Bodega ID: %d)",
                stockDisponible, cantidadRequerida, productoId, bodegaId));
        this.productoId = productoId;
        this.bodegaId = bodegaId;
        this.stockDisponible = stockDisponible;
        this.cantidadRequerida = cantidadRequerida;
    }
    
    public Long getProductoId() { return productoId; }
    public Long getBodegaId() { return bodegaId; }
    public java.math.BigDecimal getStockDisponible() { return stockDisponible; }
    public java.math.BigDecimal getCantidadRequerida() { return cantidadRequerida; }
}
