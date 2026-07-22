package com.blobai.organization.service;

import com.blobai.auth.security.AuthenticatedUser;
import com.blobai.auth.security.SecurityUtils;
import com.blobai.common.exception.AccessDeniedException;
import com.blobai.organization.domain.OrganizationMember;
import com.blobai.organization.repository.OrganizationMemberRepository;
import com.blobai.user.domain.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Central authorization guard for multi-tenant access, enforced at the service
 * layer (never in controllers).
 *
 * <p>Every organization-scoped operation must pass through {@link #assertMember}
 * or {@link #assertOwner} so that a caller can never read or mutate data
 * belonging to an organization they are not part of. {@link Role#SYSTEM_ADMIN}
 * users bypass tenant boundaries by design.
 */
@Service
public class OrganizationAccessService {

    private final OrganizationMemberRepository memberRepository;

    public OrganizationAccessService(OrganizationMemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    /** Ensures the current user may access the organization; returns their org role. */
    @Transactional(readOnly = true)
    public Role assertMember(UUID organizationId) {
        AuthenticatedUser current = SecurityUtils.getCurrentUser();
        if (current.role() == Role.SYSTEM_ADMIN) {
            return Role.SYSTEM_ADMIN;
        }
        return memberRepository
                .findByOrganizationIdAndUserId(organizationId, current.id())
                .map(OrganizationMember::getRole)
                .orElseThrow(() -> new AccessDeniedException(
                        "You do not have access to organization " + organizationId));
    }

    /** Ensures the current user owns (or is a system admin over) the organization. */
    @Transactional(readOnly = true)
    public void assertOwner(UUID organizationId) {
        Role role = assertMember(organizationId);
        if (role != Role.ORGANIZATION_OWNER && role != Role.SYSTEM_ADMIN) {
            throw new AccessDeniedException(
                    "This action requires organization owner privileges");
        }
    }
}
