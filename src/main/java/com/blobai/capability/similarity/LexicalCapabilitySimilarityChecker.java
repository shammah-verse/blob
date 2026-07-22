package com.blobai.capability.similarity;

import com.blobai.capability.domain.Capability;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Default lexical similarity checker.
 *
 * <p>Deduplication proceeds from most to least certain:
 * <ol>
 *   <li><b>Exact name</b> — identical normalized names are always the same
 *       capability.</li>
 *   <li><b>Semantic (lexical)</b> — token-set (Jaccard) overlap of the names. A
 *       category match relaxes the threshold, because two capabilities in the
 *       same category expressed with overlapping terms ("Spring Boot JWT
 *       Authentication" vs "JWT Authentication with Spring Security") are almost
 *       certainly the same intelligence.</li>
 * </ol>
 *
 * <p>No embeddings are computed here. {@link CapabilitySimilarityChecker.MatchType#VECTOR}
 * is reserved for a future implementation that plugs into the same interface.
 */
@Component
public class LexicalCapabilitySimilarityChecker implements CapabilitySimilarityChecker {

    /** Overlap threshold when the candidate and existing share a category. */
    private static final double SAME_CATEGORY_THRESHOLD = 0.5;
    /** Stricter threshold when categories differ. */
    private static final double CROSS_CATEGORY_THRESHOLD = 0.75;

    @Override
    public Optional<SimilarityMatch> findBestMatch(String candidateName,
                                                   String candidateCategory,
                                                   List<Capability> existing) {
        String candidateNormalized = CapabilityNameNormalizer.normalize(candidateName);
        Set<String> candidateTokens = CapabilityNameNormalizer.tokenize(candidateName);

        SimilarityMatch best = null;
        for (Capability capability : existing) {
            if (candidateNormalized.equals(capability.getNormalizedName())) {
                // Exact normalized-name match dominates everything else.
                return Optional.of(new SimilarityMatch(capability, 1.0, MatchType.EXACT_NAME));
            }

            double score = jaccard(candidateTokens,
                    CapabilityNameNormalizer.tokenize(capability.getName()));
            boolean sameCategory = candidateCategory != null
                    && candidateCategory.equalsIgnoreCase(capability.getCategory());
            double threshold = sameCategory ? SAME_CATEGORY_THRESHOLD : CROSS_CATEGORY_THRESHOLD;

            if (score >= threshold && (best == null || score > best.score())) {
                best = new SimilarityMatch(capability, score, MatchType.SEMANTIC_LEXICAL);
            }
        }
        return Optional.ofNullable(best);
    }

    /** Jaccard index: |A ∩ B| / |A ∪ B|. */
    private double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        long intersection = a.stream().filter(b::contains).count();
        long union = a.size() + b.size() - intersection;
        return union == 0 ? 0.0 : (double) intersection / union;
    }
}
