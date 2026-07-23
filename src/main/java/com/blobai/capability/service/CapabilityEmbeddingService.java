package com.blobai.capability.service;

import com.blobai.capability.domain.Capability;
import com.blobai.capability.domain.CapabilityEmbedding;
import com.blobai.capability.repository.CapabilityEmbeddingRepository;
import com.blobai.capability.similarity.EmbeddingProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Computes and persists capability embeddings for semantic deduplication.
 *
 * <p>Only active when {@code blobai.features.vector-similarity.enabled=true}.
 * {@link CapabilityService} injects this as an {@code Optional}, so when the
 * feature is off no embeddings are computed and no external calls are made.
 *
 * <p>Embedding is best-effort with respect to the capability write: a provider
 * failure is logged and swallowed rather than rolled back, because losing the
 * capability itself (the core IP) to a transient embedding-API outage would be
 * a worse outcome than a temporarily missing vector. The vector is recomputed
 * on the next meaningful update.
 */
@Service
@ConditionalOnProperty(name = "blobai.features.vector-similarity.enabled", havingValue = "true")
public class CapabilityEmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(CapabilityEmbeddingService.class);

    private final CapabilityEmbeddingRepository embeddingRepository;
    private final EmbeddingProvider embeddingProvider;

    public CapabilityEmbeddingService(CapabilityEmbeddingRepository embeddingRepository,
                                      EmbeddingProvider embeddingProvider) {
        this.embeddingRepository = embeddingRepository;
        this.embeddingProvider = embeddingProvider;
    }

    /**
     * Computes an embedding for the capability's semantic content (name +
     * description) and upserts it. Failures are logged and swallowed so the
     * capability write is never lost to a transient embedding outage.
     */
    @Transactional
    public void upsertEmbedding(Capability capability) {
        try {
            float[] vector = embeddingProvider.embed(embeddingText(capability));
            CapabilityEmbedding entity = embeddingRepository
                    .findByCapabilityId(capability.getId())
                    .orElseGet(CapabilityEmbedding::new);
            entity.setCapabilityId(capability.getId());
            entity.setEmbedding(toDoubleArray(vector));
            entity.setModelId(embeddingProvider.modelId());
            embeddingRepository.save(entity);
        } catch (RuntimeException ex) {
            log.warn("Failed to compute/persist embedding for capability {}; "
                    + "vector dedup will fall back to lexical until recomputed",
                    capability.getId(), ex);
        }
    }

    /** The text embedded for a capability: name plus description when present. */
    private String embeddingText(Capability capability) {
        String description = capability.getDescription();
        return (description == null || description.isBlank())
                ? capability.getName()
                : capability.getName() + "\n" + description;
    }

    private double[] toDoubleArray(float[] vector) {
        double[] result = new double[vector.length];
        for (int i = 0; i < vector.length; i++) {
            result[i] = vector[i];
        }
        return result;
    }
}
