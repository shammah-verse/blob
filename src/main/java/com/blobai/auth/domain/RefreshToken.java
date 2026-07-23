package com.blobai.auth.domain;

import com.blobai.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * A persisted, opaque refresh token used to obtain new short-lived access
 * tokens without re-authenticating.
 *
 * <p>The raw token value is never stored; only its {@link #tokenHash} (a SHA-256
 * hex digest) is persisted, so a database disclosure cannot be replayed. Tokens
 * are single-use: on refresh the presented token is revoked and {@link #replacedBy}
 * points at its successor, giving a rotation chain for audit and reuse detection.
 */
@Getter
@Setter
@Entity
@Table(name = "refresh_tokens")
@NoArgsConstructor
public class RefreshToken extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "replaced_by")
    private UUID replacedBy;

    /** A token is usable only while it is neither revoked nor past expiry. */
    public boolean isActive(Instant now) {
        return revokedAt == null && expiresAt.isAfter(now);
    }
}
