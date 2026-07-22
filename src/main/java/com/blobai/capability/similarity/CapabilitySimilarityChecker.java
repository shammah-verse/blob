package com.blobai.capability.similarity;

import com.blobai.capability.domain.Capability;

import java.util.List;
import java.util.Optional;

/**
 * Strategy for deciding whether a proposed capability duplicates an existing one.
 *
 * <p>This interface is the extension point that keeps deduplication open to
 * future improvement. The current implementation uses lexical matching (exact
 * normalized name, category agreement, token overlap). A future implementation
 * can compute embedding/vector similarity behind the same contract without any
 * change to the capability service.
 */
public interface CapabilitySimilarityChecker {

    /**
     * Evaluates a candidate against existing capabilities in the same tenant.
     *
     * @param candidateName     proposed capability name
     * @param candidateCategory proposed category
     * @param existing          active capabilities to compare against (same organization)
     * @return the best match found, if any is strong enough to be treated as a duplicate
     */
    Optional<SimilarityMatch> findBestMatch(String candidateName,
                                            String candidateCategory,
                                            List<Capability> existing);

    /** Result of a similarity evaluation. */
    record SimilarityMatch(Capability capability, double score, MatchType type) {
    }

    /** How a match was determined, most-to-least certain. */
    enum MatchType {
        EXACT_NAME,
        SEMANTIC_LEXICAL,
        VECTOR
    }
}
