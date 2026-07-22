package com.blobai.execution.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Payload that drives an execution to a terminal state.
 *
 * <p>Records the outcome and the resources consumed. When {@code successful} is
 * true and the execution references a capability, {@code tokensSaved} is
 * attributed to that capability's cumulative savings.
 */
public record CompleteExecutionRequest(

        @NotNull(message = "successful is required")
        Boolean successful,

        @PositiveOrZero(message = "durationMs must not be negative")
        Long durationMs,

        @PositiveOrZero(message = "tokenUsage must not be negative")
        Long tokenUsage,

        @PositiveOrZero(message = "tokensSaved must not be negative")
        Long tokensSaved,

        @Size(max = 100_000)
        String output
) {
}
