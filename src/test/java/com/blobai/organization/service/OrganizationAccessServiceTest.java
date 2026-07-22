package com.blobai.organization.service;

import com.blobai.auth.security.AuthenticatedUser;
import com.blobai.common.exception.AccessDeniedException;
import com.blobai.organization.domain.OrganizationMember;
import com.blobai.organization.repository.OrganizationMemberRepository;
import com.blobai.user.domain.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.when;

/**
 * Verifies the multi-tenant access guard: members may access their own
 * organization, non-members are denied, owner-only actions require the owner
 * role, and system admins bypass tenant boundaries.
 */
@ExtendWith(MockitoExtension.class)
class OrganizationAccessServiceTest {

    @Mock
    private OrganizationMemberRepository memberRepository;

    private OrganizationAccessService accessService;

    private final UUID organizationId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    void initService() {
        accessService = new OrganizationAccessService(memberRepository);
    }

    private void authenticateAs(UUID id, Role role) {
        AuthenticatedUser principal = new AuthenticatedUser(id, "user@blobai.com", role);
        var auth = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("a member of the organization is granted access")
    void memberIsAllowed() {
        initService();
        authenticateAs(userId, Role.MEMBER);
        OrganizationMember member = new OrganizationMember();
        member.setOrganizationId(organizationId);
        member.setUserId(userId);
        member.setRole(Role.MEMBER);
        when(memberRepository.findByOrganizationIdAndUserId(organizationId, userId))
                .thenReturn(Optional.of(member));

        Role resolved = accessService.assertMember(organizationId);

        assertThat(resolved).isEqualTo(Role.MEMBER);
    }

    @Test
    @DisplayName("a non-member is denied access to another tenant's organization")
    void nonMemberIsDenied() {
        initService();
        authenticateAs(userId, Role.MEMBER);
        when(memberRepository.findByOrganizationIdAndUserId(organizationId, userId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> accessService.assertMember(organizationId))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("owner-only actions reject a plain member")
    void memberCannotPerformOwnerAction() {
        initService();
        authenticateAs(userId, Role.MEMBER);
        OrganizationMember member = new OrganizationMember();
        member.setOrganizationId(organizationId);
        member.setUserId(userId);
        member.setRole(Role.MEMBER);
        when(memberRepository.findByOrganizationIdAndUserId(organizationId, userId))
                .thenReturn(Optional.of(member));

        assertThatThrownBy(() -> accessService.assertOwner(organizationId))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("a system admin bypasses tenant membership checks")
    void systemAdminBypassesTenancy() {
        initService();
        authenticateAs(userId, Role.SYSTEM_ADMIN);

        assertThatCode(() -> accessService.assertOwner(organizationId)).doesNotThrowAnyException();
        assertThat(accessService.assertMember(organizationId)).isEqualTo(Role.SYSTEM_ADMIN);
    }
}
