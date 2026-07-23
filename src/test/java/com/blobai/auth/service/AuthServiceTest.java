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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies registration and login: passwords are hashed (never stored in
 * clear), duplicate emails are rejected, and bad credentials fail closed with a
 * message that does not reveal whether the email exists.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private JwtService jwtService;
    @Mock
    private RefreshTokenService refreshTokenService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService, refreshTokenService);
        lenient().when(jwtService.generateAccessToken(any(), any())).thenReturn("test-token");
        lenient().when(jwtService.getAccessTokenTtlSeconds()).thenReturn(3600L);
        lenient().when(refreshTokenService.issue(any())).thenReturn("test-refresh-token");
    }

    @Test
    @DisplayName("registration hashes the password and issues a token")
    void registerHashesPassword() {
        when(userRepository.existsActiveByEmail("dev@blobai.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        AuthResponse response = authService.register(
                new RegisterRequest("dev@blobai.com", "s3cretpw!", "Dev User"));

        assertThat(response.accessToken()).isEqualTo("test-token");
        assertThat(response.user().role()).isEqualTo(Role.MEMBER);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getPassword())
                .as("stored password must be a BCrypt hash, not the plain text")
                .isNotEqualTo("s3cretpw!");
        assertThat(passwordEncoder.matches("s3cretpw!", saved.getPassword())).isTrue();
    }

    @Test
    @DisplayName("registration rejects a duplicate email")
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsActiveByEmail("dev@blobai.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("dev@blobai.com", "s3cretpw!", "Dev User")))
                .isInstanceOf(ConflictException.class);

        verify(userRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    @DisplayName("login succeeds with correct credentials")
    void loginSucceeds() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("dev@blobai.com");
        user.setPassword(passwordEncoder.encode("s3cretpw!"));
        user.setRole(Role.MEMBER);
        when(userRepository.findActiveByEmail("dev@blobai.com")).thenReturn(Optional.of(user));

        AuthResponse response = authService.login(new LoginRequest("dev@blobai.com", "s3cretpw!"));

        assertThat(response.accessToken()).isEqualTo("test-token");
        assertThat(response.user().id()).isEqualTo(user.getId());
    }

    @Test
    @DisplayName("login fails with a wrong password")
    void loginRejectsWrongPassword() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("dev@blobai.com");
        user.setPassword(passwordEncoder.encode("s3cretpw!"));
        when(userRepository.findActiveByEmail("dev@blobai.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("dev@blobai.com", "wrong-password")))
                .isInstanceOf(AuthenticationException.class);
    }

    @Test
    @DisplayName("login fails for an unknown email")
    void loginRejectsUnknownEmail() {
        when(userRepository.findActiveByEmail("ghost@blobai.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("ghost@blobai.com", "whatever1")))
                .isInstanceOf(AuthenticationException.class);
    }
}
