package com.blobai.capability.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Payload for creating (or evolving) a capability within an organization. */
public record CreateCapabilityRequest(

        @NotNull(message = "organizationId is required")
        UUID organizationId,

        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        @NotBlank(message = "category is required")
        @Size(max = 100)
        String category,

        @Size(max = 5000)
        String description,

        UUID workflowId
) {
}
