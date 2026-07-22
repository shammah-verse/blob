package com.blobai.agent.dto;

import com.blobai.agent.domain.Agent;

import java.util.UUID;

public record AgentResponse(
        UUID id,
        String name,
        String specialization,
        String description,
        long totalExecutions,
        long successfulExecutions,
        double successRate
) {
    public static AgentResponse from(Agent agent) {
        return new AgentResponse(
                agent.getId(),
                agent.getName(),
                agent.getSpecialization(),
                agent.getDescription(),
                agent.getTotalExecutions(),
                agent.getSuccessfulExecutions(),
                agent.getSuccessRate());
    }
}
