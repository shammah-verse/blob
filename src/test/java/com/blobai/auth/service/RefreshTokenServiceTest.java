package com.blobai.auth.service;

import com.blobai.auth.domain.RefreshToken;
import com.blobai.auth.jwt.JwtProperties;
import com.blobai.auth.repository.RefreshTokenRepository;
import com.blobai.common.exception.AuthenticationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository repository;

    private RefreshTokenService service;

    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties(
                "test-secret-at-least-32-bytes-long!!", Duration.ofHours(1), Duration.ofDays(30), "blob-ai");
        service = new RefreshTokenService(repository, props);
    }

    @Test
    @DisplayName("issue persists a hashed token and returns a non-blank raw value")
    void issueStoresHashNotRaw() {
        when(repository.save(any(RefreshToken.class))).thenAnswer(inv -> {
            RefreshToken t = inv.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });

        String raw = service.issue(userId);

        assertThat(raw).isNotBlank();
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(captor.capture());
        RefreshToken saved = captor.getValue();
        assertThat(saved.getTokenHash()).isNotEqualTo(raw);
        assertThat(saved.getTokenHash()).hasSize(64); // SHA-256 hex
        assertThat(saved.getUserId()).isEqualTo(userId);
    }

    @Test
    @DisplayName("rotate revokes the presented token and issues a successor")
    void rotateRevokesAndIssuesSuccessor() {
        // Issue a real token so we have a valid raw value (and its stored hash) to rotate.
        when(repository.save(any(RefreshToken.class))).thenAnswer(inv -> {
            RefreshToken t = inv.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });
        String rawToken = service.issue(userId);

        ArgumentCaptor<RefreshToken> issuedCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(issuedCaptor.capture());
        RefreshToken stored = issuedCaptor.getValue();

        when(repository.findByTokenHash(stored.getTokenHash())).thenReturn(Optional.of(stored));

        RefreshTokenService.Rotation rotation = service.rotate(rawToken);

        assertThat(rotation.userId()).isEqualTo(userId);
        assertThat(rotation.rawToken()).isNotBlank().isNotEqualTo(rawToken);
        assertThat(stored.getRevokedAt()).isNotNull();
    }

    @Test
    @DisplayName("rotate rejects an unknown token")
    void rotateRejectsUnknownToken() {
        when(repository.findByTokenHash(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rotate("unknown-token"))
                .isInstanceOf(AuthenticationException.class);
    }

    @Test
    @DisplayName("rotate detects reuse: revokes all active tokens for the user")
    void rotateDetectsReuse() {
        when(repository.save(any(RefreshToken.class))).thenAnswer(inv -> {
            RefreshToken t = inv.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });
        String rawToken = service.issue(userId);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(captor.capture());
        RefreshToken stored = captor.getValue();
        stored.setId(UUID.randomUUID());
        stored.setRevokedAt(Instant.now().minusSeconds(10)); // already revoked = reuse

        when(repository.findByTokenHash(stored.getTokenHash())).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> service.rotate(rawToken))
                .isInstanceOf(AuthenticationException.class)
                .hasMessageContaining("already been used");

        verify(repository).revokeAllActiveForUser(any(), any());
    }

    @Test
    @DisplayName("rotate rejects an expired token")
    void rotateRejectsExpiredToken() {
        when(repository.save(any(RefreshToken.class))).thenAnswer(inv -> {
            RefreshToken t = inv.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });
        String rawToken = service.issue(userId);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(captor.capture());
        RefreshToken stored = captor.getValue();
        stored.setId(UUID.randomUUID());
        stored.setExpiresAt(Instant.now().minusSeconds(1)); // expired

        when(repository.findByTokenHash(stored.getTokenHash())).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> service.rotate(rawToken))
                .isInstanceOf(AuthenticationException.class)
                .hasMessageContaining("expired");

        verify(repository, never()).revokeAllActiveForUser(any(), any());
    }

    @Test
    @DisplayName("revoke marks the token revoked; unknown tokens are ignored")
    void revokeIsIdempotent() {
        when(repository.save(any(RefreshToken.class))).thenAnswer(inv -> {
            RefreshToken t = inv.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });
        String rawToken = service.issue(userId);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(captor.capture());
        RefreshToken stored = captor.getValue();
        stored.setId(UUID.randomUUID());

        when(repository.findByTokenHash(stored.getTokenHash())).thenReturn(Optional.of(stored));

        service.revoke(rawToken);
        assertThat(stored.getRevokedAt()).isNotNull();

        // unknown token — must not throw
        when(repository.findByTokenHash(any())).thenReturn(Optional.empty());
        service.revoke("nonexistent");
    }

    // ---- helpers ----

    private RefreshToken activeToken(UUID uid) {
        RefreshToken t = new RefreshToken();
        t.setId(UUID.randomUUID());
        t.setUserId(uid);
        t.setTokenHash("placeholder");
        t.setExpiresAt(Instant.now().plusSeconds(3600));
        return t;
    }
}
