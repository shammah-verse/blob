package com.blobai.organization.dto;

import com.blobai.organization.domain.Organization;

import java.time.Instant;
import java.util.UUID;

/** Read model for an organization. */
public record OrganizationResponse(
        UUID id,
        String name,
        String slug,
        String description,
        Instant createdAt
) {
    public static OrganizationResponse from(Organization organization) {
        return new OrganizationResponse(
                organization.getId(),
                organization.getName(),
                organization.getSlug(),
                organization.getDescription(),
                organization.getCreatedAt());
    }
}
