package com.blobai.capability.similarity;

import com.blobai.capability.domain.Capability;
import com.blobai.capability.similarity.CapabilitySimilarityChecker.MatchType;
import com.blobai.capability.similarity.CapabilitySimilarityChecker.SimilarityMatch;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the lexical deduplication heuristics that keep the platform from
 * minting near-duplicate capabilities.
 */
class LexicalCapabilitySimilarityCheckerTest {

    private final LexicalCapabilitySimilarityChecker checker = new LexicalCapabilitySimilarityChecker();

    private Capability capability(String name, String category) {
        Capability c = new Capability();
        c.setId(UUID.randomUUID());
        c.setName(name);
        c.setNormalizedName(CapabilityNameNormalizer.normalize(name));
        c.setCategory(category);
        return c;
    }

    @Test
    @DisplayName("identical normalized names are an exact match")
    void exactMatchOnNormalizedName() {
        Capability existing = capability("Docker Deployment", "DEVOPS");

        Optional<SimilarityMatch> match = checker.findBestMatch(
                "docker   deployment", "DEVOPS", List.of(existing));

        assertThat(match).isPresent();
        assertThat(match.get().type()).isEqualTo(MatchType.EXACT_NAME);
        assertThat(match.get().score()).isEqualTo(1.0);
        assertThat(match.get().capability()).isSameAs(existing);
    }

    @Test
    @DisplayName("reworded capability in the same category is detected as a duplicate")
    void semanticMatchSameCategory() {
        // The canonical example from the product spec.
        Capability existing = capability("Spring Boot JWT Authentication", "SECURITY");

        Optional<SimilarityMatch> match = checker.findBestMatch(
                "JWT Authentication with Spring Security", "SECURITY", List.of(existing));

        assertThat(match).isPresent();
        assertThat(match.get().type()).isEqualTo(MatchType.SEMANTIC_LEXICAL);
        assertThat(match.get().score()).isGreaterThanOrEqualTo(0.5);
    }

    @Test
    @DisplayName("genuinely different capabilities do not match")
    void noMatchForDistinctCapabilities() {
        Capability existing = capability("PostgreSQL Optimization", "DATABASE");

        Optional<SimilarityMatch> match = checker.findBestMatch(
                "CI/CD Pipeline Setup", "DEVOPS", List.of(existing));

        assertThat(match).isEmpty();
    }

    @Test
    @DisplayName("a shared category lowers the bar compared to cross-category")
    void categoryInfluencesThreshold() {
        Capability existing = capability("Redis Caching Layer", "PERFORMANCE");

        // Same tokens, but a different category must clear the stricter bar.
        Optional<SimilarityMatch> crossCategory = checker.findBestMatch(
                "Caching Layer", "DATABASE", List.of(existing));
        Optional<SimilarityMatch> sameCategory = checker.findBestMatch(
                "Caching Layer", "PERFORMANCE", List.of(existing));

        // "caching layer" vs "redis caching layer": 2/3 = 0.66 overlap.
        assertThat(sameCategory).isPresent();
        assertThat(crossCategory).isEmpty();
    }
}
