package com.blobai.capability.domain;

import com.blobai.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * An append-only record of a single reuse of a {@link Capability}. Aggregating
 * these rows yields the capability's usage count, success rate and cumulative
 * token savings — the evidence that a capability is genuinely valuable.
 */
@Getter
@Setter
@Entity
@Table(name = "capability_usage_history")
@NoArgsConstructor
public class CapabilityUsageHistory extends BaseEntity {

    @Column(name = "capability_id", nullable = false)
    private UUID capabilityId;

    @Column(name = "project_id")
    private UUID projectId;

    @Column(name = "successful", nullable = false)
    private boolean successful = true;

    @Column(name = "tokens_saved", nullable = false)
    private long tokensSaved = 0;
}
