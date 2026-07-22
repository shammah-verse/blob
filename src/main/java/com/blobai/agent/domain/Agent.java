package com.blobai.agent.domain;

import com.blobai.common.domain.SoftDeletableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A specialized AI worker available to the platform (Backend, DevOps, Security,
 * Database, QA, ...). Agents are global rather than tenant-scoped; their
 * performance metrics accumulate across all executions they perform.
 */
@Getter
@Setter
@Entity
@Table(name = "agents")
@NoArgsConstructor
public class Agent extends SoftDeletableEntity {

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "specialization", nullable = false, length = 100)
    private String specialization;

    @Column(name = "description")
    private String description;

    @Column(name = "total_executions", nullable = false)
    private long totalExecutions = 0;

    @Column(name = "successful_executions", nullable = false)
    private long successfulExecutions = 0;

    @Column(name = "success_rate", nullable = false)
    private double successRate = 0.0;

    /** Recomputes the cached success rate from the raw counters. */
    public void recalculateSuccessRate() {
        this.successRate = totalExecutions == 0
                ? 0.0
                : (double) successfulExecutions / totalExecutions;
    }
}
