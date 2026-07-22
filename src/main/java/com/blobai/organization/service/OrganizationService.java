package com.blobai.organization.service;

import com.blobai.auth.security.SecurityUtils;
import com.blobai.common.exception.ConflictException;
import com.blobai.common.exception.ResourceNotFoundException;
import com.blobai.common.util.SlugUtils;
import com.blobai.organization.domain.Organization;
import com.blobai.organization.domain.OrganizationMember;
import com.blobai.organization.dto.CreateOrganizationRequest;
import com.blobai.organization.dto.OrganizationResponse;
import com.blobai.organization.repository.OrganizationMemberRepository;
import com.blobai.organization.repository.OrganizationRepository;
import com.blobai.user.domain.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Organization lifecycle use cases.
 *
 * <p>Creating an organization atomically makes the current user its
 * {@link Role#ORGANIZATION_OWNER}. Reads are guarded by
 * {@link OrganizationAccessService} so a caller can only resolve organizations
 * they belong to.
 */
@Service
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final OrganizationAccessService accessService;

    public OrganizationService(OrganizationRepository organizationRepository,
                               OrganizationMemberRepository memberRepository,
                               OrganizationAccessService accessService) {
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.accessService = accessService;
    }

    @Transactional
    public OrganizationResponse create(CreateOrganizationRequest request) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();

        String slug = SlugUtils.toSlug(request.name());
        if (slug.isBlank()) {
            slug = "org-" + UUID.randomUUID().toString().substring(0, 8);
        }
        if (organizationRepository.existsActiveBySlug(slug)) {
            throw new ConflictException("An organization with a similar name already exists");
        }

        Organization organization = new Organization();
        organization.setName(request.name().trim());
        organization.setSlug(slug);
        organization.setDescription(request.description());
        Organization saved = organizationRepository.save(organization);

        OrganizationMember owner = new OrganizationMember();
        owner.setOrganizationId(saved.getId());
        owner.setUserId(currentUserId);
        owner.setRole(Role.ORGANIZATION_OWNER);
        memberRepository.save(owner);

        return OrganizationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public OrganizationResponse getById(UUID organizationId) {
        accessService.assertMember(organizationId);
        Organization organization = organizationRepository.findActiveById(organizationId)
                .orElseThrow(() -> ResourceNotFoundException.of("Organization", organizationId));
        return OrganizationResponse.from(organization);
    }
}
