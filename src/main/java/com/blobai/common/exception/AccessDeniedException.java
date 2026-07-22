package com.blobai.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an authenticated principal attempts to access a resource that
 * belongs to an organization they are not a member of. This is the primary
 * guard for multi-tenant isolation at the service layer.
 */
public class AccessDeniedException extends DomainException {

    public AccessDeniedException(String message) {
        super(HttpStatus.FORBIDDEN, "ACCESS_DENIED", message);
    }
}
