package com.simanPrueba.fullstack_bakend.excepciones;

/**
 * Excepción para indicar que se debe reintentar una operación debido a deadlock.
 */
public class DeadlockRetryException extends RuntimeException {
    
    public DeadlockRetryException(String message, Throwable cause) {
        super(message, cause);
    }
}
