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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Organization membership use cases: inviting existing users, listing the member
 * directory, changing roles and removing members.
 *
 * <p>All mutating operations are {@link OrganizationAccessService#assertOwner
 * owner-gated}; listing is member-visible. Two invariants are enforced:
 * organization-scoped roles are limited to {@link Role#ORGANIZATION_OWNER} and
 * {@link Role#MEMBER}, and an organization can never be left without an owner.
 */
@Service
public class OrganizationMemberService {

    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final OrganizationAccessService accessService;

    public OrganizationMemberService(OrganizationMemberRepository memberRepository,
                                     UserRepository userRepository,
                                     OrganizationAccessService accessService) {
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.accessService = accessService;
    }

    @Transactional
    public MemberResponse addMember(UUID organizationId, AddMemberRequest request) {
        accessService.assertOwner(organizationId);
        Role role = assertOrgRole(request.role());

        User user = userRepository.findActiveByEmail(request.email())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No user exists with email " + request.email()));

        if (memberRepository.existsByOrganizationIdAndUserId(organizationId, user.getId())) {
            throw new ConflictException("User is already a member of this organization");
        }

        OrganizationMember member = new OrganizationMember();
        member.setOrganizationId(organizationId);
        member.setUserId(user.getId());
        member.setRole(role);

        return MemberResponse.from(memberRepository.save(member), user);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(UUID organizationId) {
        accessService.assertMember(organizationId);

        List<OrganizationMember> members = memberRepository.findByOrganizationId(organizationId);
        Map<UUID, User> usersById = userRepository
                .findActiveByIds(members.stream().map(OrganizationMember::getUserId).toList())
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return members.stream()
                .map(member -> MemberResponse.from(member, usersById.get(member.getUserId())))
                .toList();
    }

    @Transactional
    public MemberResponse updateRole(UUID organizationId, UUID userId, UpdateMemberRoleRequest request) {
        accessService.assertOwner(organizationId);
        Role newRole = assertOrgRole(request.role());

        OrganizationMember member = requireMember(organizationId, userId);

        // Demoting the last remaining owner would orphan the organization.
        if (member.getRole() == Role.ORGANIZATION_OWNER
                && newRole != Role.ORGANIZATION_OWNER
                && isLastOwner(organizationId)) {
            throw new ValidationException("Cannot change the role of the organization's last owner");
        }

        member.setRole(newRole);
        OrganizationMember saved = memberRepository.save(member);
        return MemberResponse.from(saved, userRepository.findActiveById(userId).orElse(null));
    }

    @Transactional
    public void removeMember(UUID organizationId, UUID userId) {
        accessService.assertOwner(organizationId);

        OrganizationMember member = requireMember(organizationId, userId);

        if (member.getRole() == Role.ORGANIZATION_OWNER && isLastOwner(organizationId)) {
            throw new ValidationException("Cannot remove the organization's last owner");
        }

        memberRepository.delete(member);
    }

    private OrganizationMember requireMember(UUID organizationId, UUID userId) {
        return memberRepository.findByOrganizationIdAndUserId(organizationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User " + userId + " is not a member of this organization"));
    }

    private boolean isLastOwner(UUID organizationId) {
        return memberRepository.countByOrganizationIdAndRole(
                organizationId, Role.ORGANIZATION_OWNER) <= 1;
    }

    /**
     * Organization membership carries only {@link Role#ORGANIZATION_OWNER} or
     * {@link Role#MEMBER}; {@link Role#SYSTEM_ADMIN} is a platform-level role and
     * cannot be assigned through membership.
     */
    private Role assertOrgRole(Role role) {
        if (role != Role.ORGANIZATION_OWNER && role != Role.MEMBER) {
            throw new ValidationException(
                    "Organization role must be ORGANIZATION_OWNER or MEMBER");
        }
        return role;
    }
}
