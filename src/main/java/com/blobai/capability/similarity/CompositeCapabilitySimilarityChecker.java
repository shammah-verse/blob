package com.blobai.capability.similarity;

import com.blobai.capability.domain.Capability;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Composite similarity checker that tries vector similarity first, then falls
 * back to lexical matching.
 *
 * <p>Declared {@link Primary} so it replaces {@link LexicalCapabilitySimilarityChecker}
 * as the injected {@link CapabilitySimilarityChecker} when vector similarity is
 * enabled. The lexical checker is still invoked as a fallback, so no existing
 * deduplication behaviour is lost.
 *
 * <p>Only active when {@code blobai.features.vector-similarity.enabled=true}.
 */
@Primary
@Component
@ConditionalOnProperty(name = "blobai.features.vector-similarity.enabled", havingValue = "true")
public class CompositeCapabilitySimilarityChecker implements CapabilitySimilarityChecker {

    private final VectorCapabilitySimilarityChecker vectorChecker;
    private final LexicalCapabilitySimilarityChecker lexicalChecker;

    public CompositeCapabilitySimilarityChecker(VectorCapabilitySimilarityChecker vectorChecker,
                                                LexicalCapabilitySimilarityChecker lexicalChecker) {
        this.vectorChecker = vectorChecker;
        this.lexicalChecker = lexicalChecker;
    }

    @Override
    public Optional<SimilarityMatch> findBestMatch(String candidateName,
                                                   String candidateCategory,
                                                   List<Capability> existing) {
        Optional<SimilarityMatch> vectorMatch = vectorChecker.findBestMatch(
                candidateName, candidateCategory, existing);
        if (vectorMatch.isPresent()) {
            return vectorMatch;
        }
        return lexicalChecker.findBestMatch(candidateName, candidateCategory, existing);
    }
}
