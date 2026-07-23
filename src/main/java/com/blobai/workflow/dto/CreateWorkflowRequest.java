package com.blobai.workflow.dto;

import com.blobai.workflow.domain.WorkflowStep;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/** Payload for creating a workflow within an organization. */
public record CreateWorkflowRequest(

        @NotNull(message = "organizationId is required")
        UUID organizationId,

        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        @Size(max = 2000)
        String description,

        List<WorkflowStep> steps
) {
}
