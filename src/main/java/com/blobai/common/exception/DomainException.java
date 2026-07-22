package com.blobai.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class for all domain exceptions that map deterministically to an HTTP
 * status and a stable error code. The {@link com.blobai.common.exception.GlobalExceptionHandler}
 * translates these into a consistent {@link com.blobai.common.api.ApiResponse}.
 */
public abstract class DomainException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    protected DomainException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
