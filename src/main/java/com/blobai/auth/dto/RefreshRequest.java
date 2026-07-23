package com.blobai.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** Payload for {@code POST /api/auth/refresh}. */
public record RefreshRequest(
        @NotBlank(message = "refreshToken is required")
        String refreshToken
) {
}
