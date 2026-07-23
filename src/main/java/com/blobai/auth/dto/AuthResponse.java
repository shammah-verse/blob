package com.blobai.auth.dto;

import com.blobai.user.domain.Role;

import java.util.UUID;

/** Authentication result returned by register, login, and token refresh. */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        UserSummary user
) {
    public record UserSummary(UUID id, String email, String fullName, Role role) {
    }
}
