package com.blobai.common.exception;

import org.springframework.http.HttpStatus;

/** Thrown when a request conflicts with existing state (e.g. duplicate email). */
public class ConflictException extends DomainException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, "CONFLICT", message);
    }
}
