package com.blobai.workflow.dto;

import com.blobai.workflow.domain.Workflow;
import com.blobai.workflow.domain.WorkflowStep;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record WorkflowResponse(
        UUID id,
        UUID organizationId,
        String name,
        String description,
        List<WorkflowStep> steps,
        Instant createdAt
) {
    public static WorkflowResponse from(Workflow workflow) {
        return new WorkflowResponse(
                workflow.getId(),
                workflow.getOrganizationId(),
                workflow.getName(),
                workflow.getDescription(),
                workflow.getSteps(),
                workflow.getCreatedAt());
    }
}
