package com.blobai.capability.dto;

import com.blobai.capability.domain.Capability;

import java.time.Instant;
import java.util.UUID;

public record CapabilityResponse(
        UUID id,
        UUID organizationId,
        UUID workflowId,
        String name,
        String category,
        String description,
        double successRate,
        long usageCount,
        long tokenSavings,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public static CapabilityResponse from(Capability capability) {
        return new CapabilityResponse(
                capability.getId(),
                capability.getOrganizationId(),
                capability.getWorkflowId(),
                capability.getName(),
                capability.getCategory(),
                capability.getDescription(),
                capability.getSuccessRate(),
                capability.getUsageCount(),
                capability.getTokenSavings(),
                capability.getCurrentVersion(),
                capability.getCreatedAt(),
                capability.getUpdatedAt());
    }
}
