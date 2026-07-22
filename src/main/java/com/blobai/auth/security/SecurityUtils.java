package com.blobai.auth.security;

import com.blobai.common.exception.AuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

/**
 * Convenience accessors for the authenticated principal. The service layer uses
 * these to determine "who is calling" without depending on Spring Security types.
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static AuthenticatedUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new AuthenticationException("No authenticated user in context");
        }
        return user;
    }

    public static UUID getCurrentUserId() {
        return getCurrentUser().id();
    }
}
