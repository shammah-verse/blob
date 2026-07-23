package com.blobai.capability.similarity;

import com.blobai.capability.domain.Capability;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Embedding-based capability similarity checker.
 *
 * <p>Computes cosine similarity between the candidate name's embedding and each
 * existing capability's name embedding. Because {@link EmbeddingProvider}
 * implementations are expected to return L2-normalized vectors, cosine
 * similarity reduces to a dot product.
 *
 * <p>Only active when {@code blobai.features.vector-similarity.enabled=true}.
 * The threshold (0.85) is intentionally conservative: a vector match is only
 * declared when the embeddings are very close, reducing false positives from
 * semantically adjacent but distinct capabilities.
 */
@Component
@ConditionalOnProperty(name = "blobai.features.vector-similarity.enabled", havingValue = "true")
public class VectorCapabilitySimilarityChecker implements CapabilitySimilarityChecker {

    private static final double VECTOR_THRESHOLD = 0.85;

    private final EmbeddingProvider embeddingProvider;

    public VectorCapabilitySimilarityChecker(EmbeddingProvider embeddingProvider) {
        this.embeddingProvider = embeddingProvider;
    }

    @Override
    public Optional<SimilarityMatch> findBestMatch(String candidateName,
                                                   String candidateCategory,
                                                   List<Capability> existing) {
        float[] candidateEmbedding = embeddingProvider.embed(candidateName);

        SimilarityMatch best = null;
        for (Capability capability : existing) {
            float[] existingEmbedding = embeddingProvider.embed(capability.getName());
            double score = cosineSimilarity(candidateEmbedding, existingEmbedding);
            if (score >= VECTOR_THRESHOLD && (best == null || score > best.score())) {
                best = new SimilarityMatch(capability, score, MatchType.VECTOR);
            }
        }
        return Optional.ofNullable(best);
    }

    /** Dot product of two L2-normalized vectors equals their cosine similarity. */
    private double cosineSimilarity(float[] a, float[] b) {
        double dot = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
        }
        return dot;
    }
}
