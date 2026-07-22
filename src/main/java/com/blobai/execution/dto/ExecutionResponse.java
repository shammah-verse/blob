package com.blobai.execution.dto;

import com.blobai.execution.domain.Execution;
import com.blobai.execution.domain.ExecutionStatus;

import java.time.Instant;
import java.util.UUID;

public record ExecutionResponse(
        UUID id,
        UUID organizationId,
        UUID projectId,
        UUID agentId,
        UUID capabilityId,
        String taskDescription,
        ExecutionStatus status,
        Long durationMs,
        long tokenUsage,
        Boolean successful,
        String output,
        Instant createdAt
) {
    public static ExecutionResponse from(Execution execution) {
        return new ExecutionResponse(
                execution.getId(),
                execution.getOrganizationId(),
                execution.getProjectId(),
                execution.getAgentId(),
                execution.getCapabilityId(),
                execution.getTaskDescription(),
                execution.getStatus(),
                execution.getDurationMs(),
                execution.getTokenUsage(),
                execution.getSuccessful(),
                execution.getOutput(),
                execution.getCreatedAt());
    }
}
