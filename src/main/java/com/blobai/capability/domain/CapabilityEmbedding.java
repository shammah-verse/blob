package com.blobai.capability.domain;

import com.blobai.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * A persisted embedding vector for a {@link Capability}, enabling semantic
 * (vector) deduplication without re-embedding existing capabilities on every
 * comparison.
 *
 * <p>The vector is stored in the {@code embedding} column (PostgreSQL
 * {@code float8[]}) and mapped as a {@code double[]} via Hibernate's array
 * support. {@link #modelId} records which provider/model produced the vector so
 * stale embeddings can be detected and refreshed when the provider changes.
 * There is one embedding per capability (unique index on {@code capability_id}).
 */
@Getter
@Setter
@Entity
@Table(name = "capability_embeddings")
@NoArgsConstructor
public class CapabilityEmbedding extends BaseEntity {

    @Column(name = "capability_id", nullable = false)
    private UUID capabilityId;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "embedding", nullable = false)
    private double[] embedding;

    @Column(name = "model_id", nullable = false)
    private String modelId;
}
