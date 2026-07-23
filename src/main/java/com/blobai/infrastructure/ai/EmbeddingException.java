package com.blobai.infrastructure.ai;

/**
 * Thrown when an embedding provider fails to produce a usable vector.
 * Maps to HTTP 502 via GlobalExceptionHandler.
 */
public class EmbeddingException extends RuntimeException {
    public EmbeddingException(String message) {
        super(message);
    }

    public EmbeddingException(String message, Throwable cause) {
        super(message, cause);
    }
}
