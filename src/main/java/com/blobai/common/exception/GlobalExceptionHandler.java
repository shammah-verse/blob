package com.blobai.common.exception;

import com.blobai.common.api.ApiError;
import com.blobai.common.api.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Centralised translation of exceptions into the {@link ApiResponse} envelope.
 *
 * <p>Controllers never build error responses themselves; they let exceptions
 * propagate and this advice guarantees a single, consistent error contract.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** All deliberate domain exceptions carry their own status and code. */
    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiResponse<Void>> handleDomain(DomainException ex) {
        if (ex.getStatus().is5xxServerError()) {
            log.error("Domain error [{}]", ex.getCode(), ex);
        } else {
            log.debug("Domain error [{}]: {}", ex.getCode(), ex.getMessage());
        }
        return ResponseEntity.status(ex.getStatus())
                .body(ApiResponse.error(ApiError.of(ex.getCode(), ex.getMessage())));
    }

    /** Bean-validation failures on {@code @Valid} request bodies. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, List<String>> fieldErrors = new TreeMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors
                    .computeIfAbsent(fieldError.getField(), k -> new ArrayList<>())
                    .add(fieldError.getDefaultMessage());
        }
        ApiError error = ApiError.of("VALIDATION_ERROR", "Request validation failed", fieldErrors);
        return ResponseEntity.badRequest().body(ApiResponse.error(error));
    }

    /** Spring Security method-level authorization failures. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleSpringAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error(ApiError.of("ACCESS_DENIED", "Access is denied")));
    }

    /** Fallback: never leak stack traces or internal detail to clients. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(ApiError.of("INTERNAL_ERROR", "An unexpected error occurred")));
    }
}
