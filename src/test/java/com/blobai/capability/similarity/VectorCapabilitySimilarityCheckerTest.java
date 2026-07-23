package com.blobai.capability.similarity;

import com.blobai.capability.domain.Capability;
import com.blobai.capability.domain.CapabilityEmbedding;
import com.blobai.capability.repository.CapabilityEmbeddingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;

/**
 * Verifies vector-based capability similarity using the stub embedding provider
 * and a mocked embedding repository. No real LLM or external service is required.
 *
 * <p>Each existing capability's stored embedding is the stub provider's vector
 * for that capability's name, mirroring how {@code CapabilityEmbeddingService}
 * would have persisted it at write time.
 */
@ExtendWith(MockitoExtension.class)
class VectorCapabilitySimilarityCheckerTest {

    @Mock
    private CapabilityEmbeddingRepository embeddingRepository;

    private VectorCapabilitySimilarityChecker checker;
    private StubEmbeddingProvider embeddingProvider;

    @BeforeEach
    void setUp() {
        embeddingProvider = new StubEmbeddingProvider();
        checker = new VectorCapabilitySimilarityChecker(embeddingProvider, embeddingRepository);
    }

    @Test
    @DisplayName("identical names produce a match with score near 1.0")
    void identicalNamesMatch() {
        Capability existing = capabilityWithStoredEmbedding("Spring Boot JWT Authentication", "SECURITY");
        Optional<CapabilitySimilarityChecker.SimilarityMatch> match =
                checker.findBestMatch("Spring Boot JWT Authentication", "SECURITY", List.of(existing));

        assertThat(match).isPresent();
        assertThat(match.get().score()).isGreaterThan(0.99);
        assertThat(match.get().type()).isEqualTo(CapabilitySimilarityChecker.MatchType.VECTOR);
    }

    @Test
    @DisplayName("completely unrelated names do not match")
    void unrelatedNamesDoNotMatch() {
        Capability existing = capabilityWithStoredEmbedding("Docker Deployment Pipeline", "DEVOPS");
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
    @DisplayName("candidate without a stored embedding is skipped")
    void skipsCandidateWithoutStoredEmbedding() {
        Capability existing = capability("Spring Boot JWT Authentication", "SECURITY");
        lenient().when(embeddingRepository.findByCapabilityId(existing.getId()))
                .thenReturn(Optional.empty());

        Optional<CapabilitySimilarityChecker.SimilarityMatch> match =
                checker.findBestMatch("Spring Boot JWT Authentication", "SECURITY", List.of(existing));

        assertThat(match).isEmpty();
    }

    @Test
    @DisplayName("returns the best match when multiple candidates exist")
    void returnsBestMatchAmongMultiple() {
        Capability close = capabilityWithStoredEmbedding("Spring Boot JWT Authentication", "SECURITY");
        Capability unrelated = capabilityWithStoredEmbedding("Docker Deployment", "DEVOPS");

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

        Capability existing = capabilityWithStoredEmbedding("Spring Boot JWT Authentication", "SECURITY");
        Optional<CapabilitySimilarityChecker.SimilarityMatch> match =
                composite.findBestMatch("Spring Boot JWT Authentication", "SECURITY", List.of(existing));

        assertThat(match).isPresent();
        assertThat(match.get().type()).isEqualTo(CapabilitySimilarityChecker.MatchType.VECTOR);
    }

    @Test
    @DisplayName("composite falls back to lexical when vector finds no stored embedding")
    void compositeFallsBackToLexical() {
        CompositeCapabilitySimilarityChecker composite =
                new CompositeCapabilitySimilarityChecker(checker, new LexicalCapabilitySimilarityChecker());

        // No stored embedding for this capability, but high lexical token overlap,
        // so the composite must fall back to the lexical checker.
        Capability existing = capability("Spring Boot JWT Authentication", "SECURITY");
        lenient().when(embeddingRepository.findByCapabilityId(existing.getId()))
                .thenReturn(Optional.empty());

        Optional<CapabilitySimilarityChecker.SimilarityMatch> match =
                composite.findBestMatch("JWT Authentication Spring Security", "SECURITY", List.of(existing));

        assertThat(match).isPresent();
        assertThat(match.get().type()).isEqualTo(CapabilitySimilarityChecker.MatchType.SEMANTIC_LEXICAL);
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

    // ---- helpers ----

    private Capability capability(String name, String category) {
        Capability c = new Capability();
        c.setId(UUID.randomUUID());
        c.setName(name);
        c.setCategory(category);
        c.setNormalizedName(CapabilityNameNormalizer.normalize(name));
        return c;
    }

    /**
     * Builds a capability and stubs the repository to return its stored
     * embedding — the stub provider's vector for the capability's name, exactly
     * as CapabilityEmbeddingService would have persisted it.
     */
    private Capability capabilityWithStoredEmbedding(String name, String category) {
        Capability c = capability(name, category);
        float[] vector = embeddingProvider.embed(name);
        double[] stored = new double[vector.length];
        for (int i = 0; i < vector.length; i++) {
            stored[i] = vector[i];
        }
        CapabilityEmbedding embedding = new CapabilityEmbedding();
        embedding.setCapabilityId(c.getId());
        embedding.setEmbedding(stored);
        embedding.setModelId(embeddingProvider.modelId());
        lenient().when(embeddingRepository.findByCapabilityId(c.getId()))
                .thenReturn(Optional.of(embedding));
        return c;
    }
}
