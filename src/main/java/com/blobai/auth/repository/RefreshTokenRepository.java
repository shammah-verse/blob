package com.blobai.auth.repository;

import com.blobai.auth.domain.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Data access for {@link RefreshToken}; tokens are resolved only by their hash. */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /**
     * Revokes every still-active refresh token for a user in one statement (used
     * on logout / global sign-out). Returns the number of rows revoked.
     */
    @Modifying
    @Query("""
            update RefreshToken t set t.revokedAt = :now
            where t.userId = :userId and t.revokedAt is null and t.expiresAt > :now
            """)
    int revokeAllActiveForUser(UUID userId, Instant now);
}
