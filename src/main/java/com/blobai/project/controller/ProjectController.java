package com.blobai.project.controller;

import com.blobai.common.api.ApiResponse;
import com.blobai.common.api.PageResponse;
import com.blobai.project.dto.CreateProjectRequest;
import com.blobai.project.dto.ProjectResponse;
import com.blobai.project.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProjectResponse> create(@Valid @RequestBody CreateProjectRequest request) {
        return ApiResponse.success(projectService.create(request));
    }

    /** Lists projects for an organization the caller belongs to. */
    @GetMapping
    public ApiResponse<PageResponse<ProjectResponse>> list(
            @RequestParam UUID organizationId,
            Pageable pageable) {
        return ApiResponse.success(projectService.listByOrganization(organizationId, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProjectResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(projectService.getById(id));
    }
}
