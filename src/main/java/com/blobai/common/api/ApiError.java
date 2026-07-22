package com.blobai.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

/**
 * Machine-readable error detail carried inside {@link ApiResponse}.
 *
 * @param code           stable, uppercase error code (e.g. {@code RESOURCE_NOT_FOUND})
 * @param message        human-readable description
 * @param fieldErrors    per-field validation messages, when applicable
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        String code,
        String message,
        Map<String, List<String>> fieldErrors
) {

    public static ApiError of(String code, String message) {
        return new ApiError(code, message, null);
    }

    public static ApiError of(String code, String message, Map<String, List<String>> fieldErrors) {
        return new ApiError(code, message, fieldErrors);
    }
}
