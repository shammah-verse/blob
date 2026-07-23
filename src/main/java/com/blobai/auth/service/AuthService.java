package com.blobai.auth.service;

import com.blobai.auth.dto.AuthResponse;
import com.blobai.auth.dto.LoginRequest;
import com.blobai.auth.dto.RegisterRequest;
import com.blobai.auth.jwt.JwtService;
import com.blobai.common.exception.AuthenticationException;
import com.blobai.common.exception.ConflictException;
import com.blobai.user.domain.Role;
import com.blobai.user.domain.User;
import com.blobai.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Authentication use cases: registration, login, token refresh, and logout.
 *
 * <p>All credential handling lives here; controllers merely delegate. New
 * self-service registrations become platform {@link Role#MEMBER}s and gain
 * organization-scoped roles only once they create or are invited to an org.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsActiveByEmail(request.email())) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = new User();
        user.setEmail(request.email().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setRole(Role.MEMBER);

        User saved = userRepository.save(user);
        return issueTokenPair(saved);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findActiveByEmail(request.email())
                .orElseThrow(() -> new AuthenticationException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new AuthenticationException("Invalid email or password");
        }
        return issueTokenPair(user);
    }

    /**
     * Exchanges a valid refresh token for a new access + refresh token pair.
     * The presented refresh token is revoked (single-use rotation).
     */
    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        RefreshTokenService.Rotation rotation = refreshTokenService.rotate(rawRefreshToken);
        User user = userRepository.findById(rotation.userId())
                .orElseThrow(() -> new AuthenticationException("User not found"));
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail());
        AuthResponse.UserSummary summary = new AuthResponse.UserSummary(
                user.getId(), user.getEmail(), user.getFullName(), user.getRole());
        return new AuthResponse(accessToken, rotation.rawToken(), "Bearer",
                jwtService.getAccessTokenTtlSeconds(), summary);
    }

    /** Revokes the supplied refresh token (logout). Idempotent. */
    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    private AuthResponse issueTokenPair(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail());
        String refreshToken = refreshTokenService.issue(user.getId());
        AuthResponse.UserSummary summary = new AuthResponse.UserSummary(
                user.getId(), user.getEmail(), user.getFullName(), user.getRole());
        return new AuthResponse(accessToken, refreshToken, "Bearer",
                jwtService.getAccessTokenTtlSeconds(), summary);
    }
}
