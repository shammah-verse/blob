package com.blobai.auth.dto;

import com.blobai.user.domain.Role;

import java.util.UUID;

/** Authentication result returned by register and login. */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserSummary user
) {
    public record UserSummary(UUID id, String email, String fullName, Role role) {
    }
}
