package com.blobai.execution.domain;

import com.blobai.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * A task performed by an agent on a project. Executions are immutable historical
 * records (no soft deletion): they capture what was attempted, the outcome, and
 * the resources consumed, forming the evidence base from which capabilities and
 * agent performance metrics are derived.
 */
@Getter
@Setter
@Entity
@Table(name = "executions")
@NoArgsConstructor
public class Execution extends BaseEntity {

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "project_id")
    private UUID projectId;

    @Column(name = "agent_id")
    private UUID agentId;

    @Column(name = "capability_id")
    private UUID capabilityId;

    @Column(name = "task_description", nullable = false)
    private String taskDescription;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ExecutionStatus status = ExecutionStatus.PENDING;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "token_usage", nullable = false)
    private long tokenUsage = 0;

    /** Null while pending/running; set to the boolean outcome once terminal. */
    @Column(name = "successful")
    private Boolean successful;

    @Column(name = "output")
    private String output;
}
