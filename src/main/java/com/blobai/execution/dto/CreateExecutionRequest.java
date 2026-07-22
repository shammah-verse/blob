package com.blobai.execution.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Payload for recording a new execution. */
public record CreateExecutionRequest(

        @NotNull(message = "organizationId is required")
        UUID organizationId,

        @NotNull(message = "projectId is required")
        UUID projectId,

        UUID agentId,

        /** Optional capability whose reuse this execution represents. */
        UUID capabilityId,

        @NotBlank(message = "taskDescription is required")
        @Size(max = 5000)
        String taskDescription
) {
}
