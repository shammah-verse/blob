package com.blobai.organization.service;

import com.blobai.common.exception.ConflictException;
import com.blobai.common.exception.ResourceNotFoundException;
import com.blobai.common.exception.ValidationException;
import com.blobai.organization.domain.OrganizationMember;
import com.blobai.organization.dto.AddMemberRequest;
import com.blobai.organization.dto.MemberResponse;
import com.blobai.organization.dto.UpdateMemberRoleRequest;
import com.blobai.organization.repository.OrganizationMemberRepository;
import com.blobai.user.domain.Role;
import com.blobai.user.domain.User;
import com.blobai.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies owner-gated member management: role validation, the add/duplicate
 * path, and the invariant that an organization can never lose its last owner.
 */
@ExtendWith(MockitoExtension.class)
class OrganizationMemberServiceTest {

    @Mock
    private OrganizationMemberRepository memberRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private OrganizationAccessService accessService;

    private OrganizationMemberService service;

    private final UUID organizationId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new OrganizationMemberService(memberRepository, userRepository, accessService);
    }

    private User user(UUID id, String email) {
        User u = new User();
        u.setId(id);
        u.setEmail(email);
        u.setFullName("Test User");
        return u;
    }

    private OrganizationMember member(UUID userId, Role role) {
        OrganizationMember m = new OrganizationMember();
        m.setId(UUID.randomUUID());
        m.setOrganizationId(organizationId);
        m.setUserId(userId);
        m.setRole(role);
        return m;
    }

    @Test
    @DisplayName("adds an existing user as a member")
    void addsMember() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findActiveByEmail("new@blobai.com"))
                .thenReturn(Optional.of(user(userId, "new@blobai.com")));
        when(memberRepository.existsByOrganizationIdAndUserId(organizationId, userId))
                .thenReturn(false);
        when(memberRepository.save(any(OrganizationMember.class))).thenAnswer(inv -> inv.getArgument(0));

        MemberResponse result = service.addMember(
                organizationId, new AddMemberRequest("new@blobai.com", Role.MEMBER));

        assertThat(result.userId()).isEqualTo(userId);
        assertThat(result.role()).isEqualTo(Role.MEMBER);
        verify(accessService).assertOwner(organizationId);
    }

    @Test
    @DisplayName("rejects adding a member whose email has no account")
    void addRejectsUnknownUser() {
        when(userRepository.findActiveByEmail("ghost@blobai.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addMember(
                organizationId, new AddMemberRequest("ghost@blobai.com", Role.MEMBER)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(memberRepository, never()).save(any());
    }

    @Test
    @DisplayName("rejects assigning SYSTEM_ADMIN as an organization role")
    void rejectsSystemAdminRole() {
        assertThatThrownBy(() -> service.addMember(
                organizationId, new AddMemberRequest("x@blobai.com", Role.SYSTEM_ADMIN)))
                .isInstanceOf(ValidationException.class);
        verify(memberRepository, never()).save(any());
    }

    @Test
    @DisplayName("refuses to demote the last owner")
    void refusesToDemoteLastOwner() {
        UUID ownerId = UUID.randomUUID();
        when(memberRepository.findByOrganizationIdAndUserId(organizationId, ownerId))
                .thenReturn(Optional.of(member(ownerId, Role.ORGANIZATION_OWNER)));
        when(memberRepository.countByOrganizationIdAndRole(organizationId, Role.ORGANIZATION_OWNER))
                .thenReturn(1L);

        assertThatThrownBy(() -> service.updateRole(
                organizationId, ownerId, new UpdateMemberRoleRequest(Role.MEMBER)))
                .isInstanceOf(ValidationException.class);
        verify(memberRepository, never()).save(any());
    }

    @Test
    @DisplayName("allows demoting an owner when another owner remains")
    void allowsDemoteWhenAnotherOwnerRemains() {
        UUID ownerId = UUID.randomUUID();
        when(memberRepository.findByOrganizationIdAndUserId(organizationId, ownerId))
                .thenReturn(Optional.of(member(ownerId, Role.ORGANIZATION_OWNER)));
        when(memberRepository.countByOrganizationIdAndRole(organizationId, Role.ORGANIZATION_OWNER))
                .thenReturn(2L);
        when(memberRepository.save(any(OrganizationMember.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findActiveById(ownerId)).thenReturn(Optional.of(user(ownerId, "o@blobai.com")));

        MemberResponse result = service.updateRole(
                organizationId, ownerId, new UpdateMemberRoleRequest(Role.MEMBER));

        assertThat(result.role()).isEqualTo(Role.MEMBER);
    }

    @Test
    @DisplayName("refuses to remove the last owner")
    void refusesToRemoveLastOwner() {
        UUID ownerId = UUID.randomUUID();
        when(memberRepository.findByOrganizationIdAndUserId(organizationId, ownerId))
                .thenReturn(Optional.of(member(ownerId, Role.ORGANIZATION_OWNER)));
        when(memberRepository.countByOrganizationIdAndRole(organizationId, Role.ORGANIZATION_OWNER))
                .thenReturn(1L);

        assertThatThrownBy(() -> service.removeMember(organizationId, ownerId))
                .isInstanceOf(ValidationException.class);
        verify(memberRepository, never()).delete(any());
    }

    @Test
    @DisplayName("removes a regular member")
    void removesMember() {
        UUID userId = UUID.randomUUID();
        OrganizationMember m = member(userId, Role.MEMBER);
        when(memberRepository.findByOrganizationIdAndUserId(organizationId, userId))
                .thenReturn(Optional.of(m));

        service.removeMember(organizationId, userId);

        verify(memberRepository).delete(m);
    }
}
