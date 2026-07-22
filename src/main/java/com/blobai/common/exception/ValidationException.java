package com.blobai.common.exception;

import org.springframework.http.HttpStatus;

/** Thrown for invalid input that is not captured by bean validation annotations. */
public class ValidationException extends DomainException {

    public ValidationException(String message) {
        super(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }
}
