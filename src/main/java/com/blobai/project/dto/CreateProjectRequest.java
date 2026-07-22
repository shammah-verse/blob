package com.blobai.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Payload for creating a project within an organization. */
public record CreateProjectRequest(

        @NotNull(message = "organizationId is required")
        UUID organizationId,

        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        @Size(max = 2000)
        String description,

        @Size(max = 1024)
        String repositoryUrl,

        @Size(max = 100)
        String projectType
) {
}
