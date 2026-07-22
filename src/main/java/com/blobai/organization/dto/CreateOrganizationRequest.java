package com.blobai.organization.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Payload for creating an organization. */
public record CreateOrganizationRequest(

        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        @Size(max = 2000)
        String description
) {
}
