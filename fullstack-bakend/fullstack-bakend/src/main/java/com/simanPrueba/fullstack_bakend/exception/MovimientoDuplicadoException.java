package com.simanPrueba.fullstack_bakend.exception;

/**
 * Excepción cuando se intenta duplicar un movimiento con idempotency_key existente
 */
public class MovimientoDuplicadoException extends RuntimeException {
    
    private final String idempotencyKey;
    private final java.util.UUID movimientoExistenteId;
    
    public MovimientoDuplicadoException(String idempotencyKey, java.util.UUID movimientoExistenteId) {
        super(String.format("Ya existe un movimiento con idempotency_key: %s (ID: %s)",
                idempotencyKey, movimientoExistenteId));
        this.idempotencyKey = idempotencyKey;
        this.movimientoExistenteId = movimientoExistenteId;
    }
    
    public String getIdempotencyKey() { return idempotencyKey; }
    public java.util.UUID getMovimientoExistenteId() { return movimientoExistenteId; }
}
