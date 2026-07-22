package com.blobai.common.exception;

import org.springframework.http.HttpStatus;

/** Thrown when authentication fails (bad credentials, invalid/expired token). */
public class AuthenticationException extends DomainException {

    public AuthenticationException(String message) {
        super(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_FAILED", message);
    }
}
