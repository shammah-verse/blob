package com.blobai.auth.security;

import com.blobai.user.domain.Role;
import com.blobai.user.domain.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Spring Security principal backed by a Blob AI {@link User}.
 *
 * <p>Exposes the user id and platform role. Organization membership is resolved
 * per-request at the service layer (not baked into the token) so that
 * membership changes take effect immediately without re-issuing tokens.
 */
public record AuthenticatedUser(UUID id, String email, Role role) implements UserDetails {

    public static AuthenticatedUser from(User user) {
        return new AuthenticatedUser(user.getId(), user.getEmail(), user.getRole());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    /** Password is not carried on the principal; authentication is token-based. */
    @Override
    public String getPassword() {
        return null;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
