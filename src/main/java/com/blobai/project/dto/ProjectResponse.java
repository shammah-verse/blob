package com.blobai.project.dto;

import com.blobai.project.domain.Project;

import java.time.Instant;
import java.util.UUID;

public record ProjectResponse(
        UUID id,
        UUID organizationId,
        String name,
        String description,
        String repositoryUrl,
        String projectType,
        Instant createdAt
) {
    public static ProjectResponse from(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getOrganizationId(),
                project.getName(),
                project.getDescription(),
                project.getRepositoryUrl(),
                project.getProjectType(),
                project.getCreatedAt());
    }
}
