package com.blobai.auth.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Strongly-typed JWT configuration bound from {@code blobai.security.jwt.*}.
 * Secrets are supplied via environment variables; nothing is hard-coded.
 */
@ConfigurationProperties(prefix = "blobai.security.jwt")
public record JwtProperties(
        String secret,
        Duration accessTokenTtl,
        String issuer
) {
    public JwtProperties {
        if (accessTokenTtl == null) {
            accessTokenTtl = Duration.ofHours(1);
        }
        if (issuer == null || issuer.isBlank()) {
            issuer = "blob-ai";
        }
    }
}
