package com.blobai.workflow.controller;

import com.blobai.common.api.ApiResponse;
import com.blobai.common.api.PageResponse;
import com.blobai.workflow.dto.CreateWorkflowRequest;
import com.blobai.workflow.dto.WorkflowResponse;
import com.blobai.workflow.service.WorkflowService;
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
@RequestMapping("/api/workflows")
public class WorkflowController {

    private final WorkflowService workflowService;

    public WorkflowController(WorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<WorkflowResponse> create(@Valid @RequestBody CreateWorkflowRequest request) {
        return ApiResponse.success(workflowService.create(request));
    }

    /** Lists workflows for an organization the caller belongs to. */
    @GetMapping
    public ApiResponse<PageResponse<WorkflowResponse>> list(
            @RequestParam UUID organizationId,
            Pageable pageable) {
        return ApiResponse.success(workflowService.listByOrganization(organizationId, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<WorkflowResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(workflowService.getById(id));
    }
}
