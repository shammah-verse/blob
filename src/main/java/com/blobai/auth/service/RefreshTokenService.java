package com.blobai.auth.service;

import com.blobai.auth.domain.RefreshToken;
import com.blobai.auth.jwt.JwtProperties;
import com.blobai.auth.repository.RefreshTokenRepository;
import com.blobai.common.exception.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Issues, rotates and revokes opaque refresh tokens.
 *
 * <p>Refresh tokens are 256-bit random strings handed to the client once and
 * never persisted in the clear — only their SHA-256 digest is stored, so the
 * table cannot be used to mint sessions. Tokens are single-use: {@link #rotate}
 * revokes the presented token as it issues a successor, and presenting an
 * already-revoked token triggers reuse detection that revokes the whole chain
 * for that user (a stolen-token safeguard).
 */
@Service
public class RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final JwtProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository repository, JwtProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    /** Issues a new refresh token for the user and returns the raw value to hand out. */
    @Transactional
    public String issue(UUID userId) {
        return issueInternal(userId, null);
    }

    /**
     * Exchanges a valid refresh token for a fresh one, revoking the presented
     * token. Returns the owning user id and the new raw token.
     *
     * @throws AuthenticationException if the token is unknown, expired, or was
     *                                 already used/revoked (reuse detection).
     */
    @Transactional
    public Rotation rotate(String rawToken) {
        RefreshToken presented = repository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new AuthenticationException("Invalid refresh token"));

        Instant now = Instant.now();
        if (presented.getRevokedAt() != null) {
            // A revoked token is being replayed: assume compromise and revoke
            // every active token the user holds.
            repository.revokeAllActiveForUser(presented.getUserId(), now);
            throw new AuthenticationException("Refresh token has already been used");
        }
        if (!presented.getExpiresAt().isAfter(now)) {
            throw new AuthenticationException("Refresh token has expired");
        }

        UUID userId = presented.getUserId();
        presented.setRevokedAt(now);
        String newRaw = issueInternal(userId, presented);
        return new Rotation(userId, newRaw);
    }

    /** Revokes a refresh token (logout). Idempotent: unknown tokens are ignored. */
    @Transactional
    public void revoke(String rawToken) {
        repository.findByTokenHash(hash(rawToken)).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(Instant.now());
            }
        });
    }

    private String issueInternal(UUID userId, RefreshToken rotatedFrom) {
        String rawToken = generateRawToken();

        RefreshToken token = new RefreshToken();
        token.setUserId(userId);
        token.setTokenHash(hash(rawToken));
        token.setExpiresAt(Instant.now().plus(properties.refreshTokenTtl()));
        RefreshToken saved = repository.save(token);

        if (rotatedFrom != null) {
            rotatedFrom.setReplacedBy(saved.getId());
        }
        return rawToken;
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (java.security.NoSuchAlgorithmException ex) {
            // SHA-256 is guaranteed present on every JVM.
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }

    /** Result of a successful rotation: the owning user and the new raw token. */
    public record Rotation(UUID userId, String rawToken) {
    }
}
