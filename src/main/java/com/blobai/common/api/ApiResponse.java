package com.blobai.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/**
 * Consistent envelope returned by every REST endpoint.
 *
 * <p>Keeping a single response shape lets clients (web, mobile, agent runtimes,
 * external API consumers) handle success and failure uniformly.
 *
 * @param success whether the request succeeded
 * @param data    the payload on success, {@code null} on error
 * @param error   the error detail on failure, {@code null} on success
 * @param timestamp server-side response time
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        T data,
        ApiError error,
        Instant timestamp
) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null, Instant.now());
    }

    public static <T> ApiResponse<T> empty() {
        return new ApiResponse<>(true, null, null, Instant.now());
    }

    public static <T> ApiResponse<T> error(ApiError error) {
        return new ApiResponse<>(false, null, error, Instant.now());
    }
}
