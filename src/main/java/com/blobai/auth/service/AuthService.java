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

/**
 * Authentication use cases: registration and login.
 *
 * <p>All credential handling lives here (BCrypt hashing, verification, token
 * issuance); controllers merely delegate. New self-service registrations become
 * platform {@link Role#MEMBER}s and gain organization-scoped roles only once
 * they create or are invited to an organization.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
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
        return issueToken(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findActiveByEmail(request.email())
                .orElseThrow(() -> new AuthenticationException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new AuthenticationException("Invalid email or password");
        }
        return issueToken(user);
    }

    private AuthResponse issueToken(User user) {
        String token = jwtService.generateAccessToken(user.getId(), user.getEmail());
        AuthResponse.UserSummary summary = new AuthResponse.UserSummary(
                user.getId(), user.getEmail(), user.getFullName(), user.getRole());
        return new AuthResponse(token, "Bearer", jwtService.getAccessTokenTtlSeconds(), summary);
    }
}
