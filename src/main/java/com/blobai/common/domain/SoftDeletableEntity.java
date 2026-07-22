package com.blobai.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * Base for entities that support soft deletion.
 *
 * <p>Rather than physically removing rows, callers set {@link #deletedAt}. Queries
 * are expected to filter on {@code deleted_at IS NULL} so that historical
 * references (executions, usage history) remain resolvable.
 */
@Getter
@Setter
@MappedSuperclass
public abstract class SoftDeletableEntity extends BaseEntity {

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public boolean isDeleted() {
        return deletedAt != null;
    }
}
