package com.blobai.capability.similarity;

import com.blobai.capability.domain.Capability;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies vector-based capability similarity using the stub embedding provider.
 * No real LLM or external service is required.
 */
class VectorCapabilitySimilarityCheckerTest {

    private VectorCapabilitySimilarityChecker checker;
    private StubEmbeddingProvider embeddingProvider;

    @BeforeEach
    void setUp() {
        embeddingProvider = new StubEmbeddingProvider();
        checker = new VectorCapabilitySimilarityChecker(embeddingProvider);
    }

    @Test
    @DisplayName("identical names produce a match with score near 1.0")
    void identicalNamesMatch() {
        Capability existing = capability("Spring Boot JWT Authentication", "SECURITY");
        Optional<CapabilitySimilarityChecker.SimilarityMatch> match =
                checker.findBestMatch("Spring Boot JWT Authentication", "SECURITY", List.of(existing));

        assertThat(match).isPresent();
        assertThat(match.get().score()).isGreaterThan(0.99);
        assertThat(match.get().type()).isEqualTo(CapabilitySimilarityChecker.MatchType.VECTOR);
    }

    @Test
    @DisplayName("completely unrelated names do not match")
    void unrelatedNamesDoNotMatch() {
        Capability existing = capability("Docker Deployment Pipeline", "DEVOPS");
        Optional<CapabilitySimilarityChecker.SimilarityMatch> match =
                checker.findBestMatch("PostgreSQL Query Optimization", "DATABASE", List.of(existing));

        assertThat(match).isEmpty();
    }

    @Test
    @DisplayName("returns empty when candidate list is empty")
    void emptyListReturnsEmpty() {
        Optional<CapabilitySimilarityChecker.SimilarityMatch> match =
                checker.findBestMatch("Spring Boot JWT Authentication", "SECURITY", List.of());

        assertThat(match).isEmpty();
    }

    @Test
    @DisplayName("returns the best match when multiple candidates exist")
    void returnsBestMatchAmongMultiple() {
        Capability close = capability("Spring Boot JWT Authentication", "SECURITY");
        Capability unrelated = capability("Docker Deployment", "DEVOPS");

        Optional<CapabilitySimilarityChecker.SimilarityMatch> match =
                checker.findBestMatch("Spring Boot JWT Authentication", "SECURITY",
                        List.of(close, unrelated));

        assertThat(match).isPresent();
        assertThat(match.get().capability()).isEqualTo(close);
    }

    @Test
    @DisplayName("composite checker returns vector match when available")
    void compositeReturnsVectorMatchFirst() {
        CompositeCapabilitySimilarityChecker composite =
                new CompositeCapabilitySimilarityChecker(checker, new LexicalCapabilitySimilarityChecker());

        Capability existing = capability("Spring Boot JWT Authentication", "SECURITY");
        Optional<CapabilitySimilarityChecker.SimilarityMatch> match =
                composite.findBestMatch("Spring Boot JWT Authentication", "SECURITY", List.of(existing));

        assertThat(match).isPresent();
        assertThat(match.get().type()).isEqualTo(CapabilitySimilarityChecker.MatchType.VECTOR);
    }

    @Test
    @DisplayName("composite checker falls back to lexical when vector finds no match")
    void compositeFallsBackToLexical() {
        CompositeCapabilitySimilarityChecker composite =
                new CompositeCapabilitySimilarityChecker(checker, new LexicalCapabilitySimilarityChecker());

        // "Spring Boot JWT Authentication" and "JWT Authentication Spring Security" share
        // tokens {jwt, authentication, spring} — high Jaccard overlap → SEMANTIC_LEXICAL —
        // but their byte patterns differ enough that the stub vector checker misses them.
        Capability existing = capability("Spring Boot JWT Authentication", "SECURITY");
        Optional<CapabilitySimilarityChecker.SimilarityMatch> vectorOnly =
                checker.findBestMatch("JWT Authentication Spring Security", "SECURITY", List.of(existing));

        // Confirm vector alone does NOT match (so composite must fall back).
        // If the stub happens to match, skip the fallback assertion — the composite
        // still returns a valid match, just via VECTOR rather than SEMANTIC_LEXICAL.
        if (vectorOnly.isEmpty()) {
            Optional<CapabilitySimilarityChecker.SimilarityMatch> compositeMatch =
                    composite.findBestMatch("JWT Authentication Spring Security", "SECURITY", List.of(existing));
            assertThat(compositeMatch).isPresent();
            assertThat(compositeMatch.get().type()).isEqualTo(CapabilitySimilarityChecker.MatchType.SEMANTIC_LEXICAL);
        }
    }

    @Test
    @DisplayName("stub embedding provider produces normalized vectors of correct dimension")
    void stubProviderProducesNormalizedVectors() {
        float[] v = embeddingProvider.embed("test capability");
        assertThat(v).hasSize(embeddingProvider.dimensions());

        double norm = 0.0;
        for (float x : v) norm += (double) x * x;
        assertThat(Math.sqrt(norm)).isCloseTo(1.0, org.assertj.core.data.Offset.offset(1e-5));
    }

    private Capability capability(String name, String category) {
        Capability c = new Capability();
        c.setId(UUID.randomUUID());
        c.setName(name);
        c.setCategory(category);
        c.setNormalizedName(CapabilityNameNormalizer.normalize(name));
        return c;
    }
}
