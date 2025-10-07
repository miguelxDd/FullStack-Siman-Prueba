package com.simanPrueba.fullstack_bakend.util;

import com.simanPrueba.fullstack_bakend.excepciones.DeadlockRetryException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.orm.jpa.JpaSystemException;

import java.util.function.Supplier;

/**
 * Utilidad para reintentar operaciones con backoff exponencial en caso de deadlocks.
 */
@Slf4j
public class RetryHelper {
    
    private static final int MAX_RETRIES = 2;
    private static final long INITIAL_BACKOFF_MS = 50L;
    
    /**
     * Ejecuta una operación con reintentos automáticos en caso de deadlock.
     * 
     * @param operation Operación a ejecutar
     * @param operationName Nombre descriptivo para logs
     * @param <T> Tipo de retorno
     * @return Resultado de la operación
     */
    public static <T> T executeWithRetry(Supplier<T> operation, String operationName) {
        int attempt = 0;
        
        while (true) {
            try {
                return operation.get();
                
            } catch (PessimisticLockingFailureException | JpaSystemException e) {
                attempt++;
                
                if (attempt > MAX_RETRIES) {
                    log.error("Máximo de reintentos alcanzado ({}) para operación: {}", 
                             MAX_RETRIES, operationName);
                    throw new DeadlockRetryException(
                        "No se pudo completar la operación después de " + MAX_RETRIES + " reintentos: " + operationName, 
                        e
                    );
                }
                
                long backoffMs = INITIAL_BACKOFF_MS * (long) Math.pow(2, attempt - 1);
                
                log.warn("Deadlock detectado en operación '{}'. Reintento {}/{} después de {}ms", 
                         operationName, attempt, MAX_RETRIES, backoffMs);
                
                try {
                    Thread.sleep(backoffMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new DeadlockRetryException("Reintento interrumpido", ie);
                }
            }
        }
    }
    
    /**
     * Ejecuta una operación sin valor de retorno con reintentos.
     */
    public static void executeWithRetryVoid(Runnable operation, String operationName) {
        executeWithRetry(() -> {
            operation.run();
            return null;
        }, operationName);
    }
}
