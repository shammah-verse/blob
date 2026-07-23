package com.blobai.organization.dto;

import com.blobai.organization.domain.OrganizationMember;
import com.blobai.user.domain.Role;
import com.blobai.user.domain.User;

import java.time.Instant;
import java.util.UUID;

/**
 * A member of an organization, joining the membership record with the referenced
 * user's identity so callers get a usable directory entry in one response.
 */
public record MemberResponse(
        UUID userId,
        String email,
        String fullName,
        Role role,
        Instant memberSince
) {
    public static MemberResponse from(OrganizationMember member, User user) {
        return new MemberResponse(
                member.getUserId(),
                user == null ? null : user.getEmail(),
                user == null ? null : user.getFullName(),
                member.getRole(),
                member.getCreatedAt());
    }
}
