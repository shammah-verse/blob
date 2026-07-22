package com.blobai.project.service;

import com.blobai.common.api.PageResponse;
import com.blobai.common.exception.ConflictException;
import com.blobai.common.exception.ResourceNotFoundException;
import com.blobai.organization.service.OrganizationAccessService;
import com.blobai.project.domain.Project;
import com.blobai.project.dto.CreateProjectRequest;
import com.blobai.project.dto.ProjectResponse;
import com.blobai.project.repository.ProjectRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Project use cases. All operations first assert the caller's access to the
 * owning organization, so cross-tenant reads and writes are impossible.
 */
@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final OrganizationAccessService accessService;

    public ProjectService(ProjectRepository projectRepository,
                          OrganizationAccessService accessService) {
        this.projectRepository = projectRepository;
        this.accessService = accessService;
    }

    @Transactional
    public ProjectResponse create(CreateProjectRequest request) {
        accessService.assertMember(request.organizationId());

        if (projectRepository.existsActiveByOrganizationAndName(request.organizationId(), request.name())) {
            throw new ConflictException("A project with this name already exists in the organization");
        }

        Project project = new Project();
        project.setOrganizationId(request.organizationId());
        project.setName(request.name().trim());
        project.setDescription(request.description());
        project.setRepositoryUrl(request.repositoryUrl());
        project.setProjectType(request.projectType());

        return ProjectResponse.from(projectRepository.save(project));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProjectResponse> listByOrganization(UUID organizationId, Pageable pageable) {
        accessService.assertMember(organizationId);
        return PageResponse.from(
                projectRepository.findActiveByOrganization(organizationId, pageable),
                ProjectResponse::from);
    }

    @Transactional(readOnly = true)
    public ProjectResponse getById(UUID projectId) {
        Project project = projectRepository.findActiveById(projectId)
                .orElseThrow(() -> ResourceNotFoundException.of("Project", projectId));
        accessService.assertMember(project.getOrganizationId());
        return ProjectResponse.from(project);
    }
}
