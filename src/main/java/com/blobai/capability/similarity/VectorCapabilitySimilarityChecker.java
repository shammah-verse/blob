package com.blobai.capability.similarity;

import com.blobai.capability.domain.Capability;
import com.blobai.capability.domain.CapabilityEmbedding;
import com.blobai.capability.repository.CapabilityEmbeddingRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Embedding-based capability similarity checker.
 *
 * <p>Embeds the incoming candidate once, then compares it against each existing
 * capability's <em>persisted</em> embedding (loaded from
 * {@link CapabilityEmbeddingRepository}). This is the key efficiency property:
 * dedup costs a single embedding API call regardless of how many candidates
 * exist, because existing vectors were computed at write time.
 *
 * <p>Cosine similarity is computed with explicit norms, so it is correct whether
 * or not the provider returns L2-normalized vectors. Candidates without a stored
 * embedding (e.g. one written before the feature was enabled, or whose embed
 * call failed) are skipped here and left to the lexical fallback in the
 * composite checker.
 *
 * <p>Only active when {@code blobai.features.vector-similarity.enabled=true}.
 * The threshold (0.85) is intentionally conservative to avoid false positives
 * from semantically adjacent but distinct capabilities.
 */
@Component
@ConditionalOnProperty(name = "blobai.features.vector-similarity.enabled", havingValue = "true")
public class VectorCapabilitySimilarityChecker implements CapabilitySimilarityChecker {

    private static final double VECTOR_THRESHOLD = 0.85;

    private final EmbeddingProvider embeddingProvider;
    private final CapabilityEmbeddingRepository embeddingRepository;

    public VectorCapabilitySimilarityChecker(EmbeddingProvider embeddingProvider,
                                             CapabilityEmbeddingRepository embeddingRepository) {
        this.embeddingProvider = embeddingProvider;
        this.embeddingRepository = embeddingRepository;
    }

    @Override
    public Optional<SimilarityMatch> findBestMatch(String candidateName,
                                                   String candidateCategory,
                                                   List<Capability> existing) {
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        float[] candidateEmbedding = embeddingProvider.embed(candidateName);

        SimilarityMatch best = null;
        for (Capability capability : existing) {
            Optional<CapabilityEmbedding> stored =
                    embeddingRepository.findByCapabilityId(capability.getId());
            if (stored.isEmpty()) {
                continue; // no persisted vector — defer to lexical fallback
            }
            double score = cosineSimilarity(candidateEmbedding, stored.get().getEmbedding());
            if (score >= VECTOR_THRESHOLD && (best == null || score > best.score())) {
                best = new SimilarityMatch(capability, score, MatchType.VECTOR);
            }
        }
        return Optional.ofNullable(best);
    }

    /** Cosine similarity computed with explicit norms (no normalization assumed). */
    private double cosineSimilarity(float[] a, double[] b) {
        if (a.length != b.length) {
            return 0.0;
        }
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += b[i] * b[i];
        }
        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
