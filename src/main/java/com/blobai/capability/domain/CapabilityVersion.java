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
 * An immutable snapshot of a {@link Capability} at a point in its evolution. A
 * new version row is written only when a meaningful improvement is applied, so
 * the version history documents how the capability got better over time.
 */
@Getter
@Setter
@Entity
@Table(name = "capability_versions")
@NoArgsConstructor
public class CapabilityVersion extends BaseEntity {

    @Column(name = "capability_id", nullable = false)
    private UUID capabilityId;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "description")
    private String description;

    @Column(name = "change_summary")
    private String changeSummary;

    @Column(name = "success_rate", nullable = false)
    private double successRate = 0.0;
}
