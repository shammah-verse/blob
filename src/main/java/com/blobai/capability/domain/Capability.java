package com.blobai.capability.domain;

import com.blobai.common.domain.SoftDeletableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Proven, reusable intelligence — the core intellectual property of Blob AI.
 *
 * <p>Capabilities are tenant-scoped and must never multiply: rather than
 * creating near-duplicates, the platform evolves an existing capability
 * (incrementing usage, refreshing metrics, and versioning meaningful
 * improvements). {@link #normalizedName} is the first-line deduplication key and
 * is backed by a per-tenant unique index.
 */
@Getter
@Setter
@Entity
@Table(name = "capabilities")
@NoArgsConstructor
public class Capability extends SoftDeletableEntity {

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "workflow_id")
    private UUID workflowId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "normalized_name", nullable = false)
    private String normalizedName;

    @Column(name = "description")
    private String description;

    @Column(name = "category", nullable = false, length = 100)
    private String category;

    @Column(name = "success_rate", nullable = false)
    private double successRate = 0.0;

    @Column(name = "usage_count", nullable = false)
    private long usageCount = 0;

    @Column(name = "token_savings", nullable = false)
    private long tokenSavings = 0;

    @Column(name = "current_version", nullable = false)
    private int currentVersion = 1;
}
