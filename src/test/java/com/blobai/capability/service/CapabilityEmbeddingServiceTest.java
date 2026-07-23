package com.blobai.capability.service;

import com.blobai.capability.domain.Capability;
import com.blobai.capability.domain.CapabilityEmbedding;
import com.blobai.capability.repository.CapabilityEmbeddingRepository;
import com.blobai.capability.similarity.EmbeddingProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies that capability embeddings are computed and upserted, and that a
 * provider failure is swallowed so the capability write is never lost.
 */
@ExtendWith(MockitoExtension.class)
class CapabilityEmbeddingServiceTest {

    @Mock
    private CapabilityEmbeddingRepository embeddingRepository;
    @Mock
    private EmbeddingProvider embeddingProvider;

    private CapabilityEmbeddingService service;

    @BeforeEach
    void setUp() {
        service = new CapabilityEmbeddingService(embeddingRepository, embeddingProvider);
    }

    private Capability capability(String name, String description) {
        Capability c = new Capability();
        c.setId(UUID.randomUUID());
        c.setName(name);
        c.setDescription(description);
        return c;
    }

    @Test
    @DisplayName("computes embedding from name + description and inserts a new row")
    void insertsNewEmbedding() {
        Capability cap = capability("Spring Boot JWT", "Adds JWT auth");
        when(embeddingProvider.embed(any())).thenReturn(new float[]{0.1f, 0.2f, 0.3f});
        when(embeddingProvider.modelId()).thenReturn("text-embedding-3-small");
        when(embeddingRepository.findByCapabilityId(cap.getId())).thenReturn(Optional.empty());
        when(embeddingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.upsertEmbedding(cap);

        ArgumentCaptor<CapabilityEmbedding> captor = ArgumentCaptor.forClass(CapabilityEmbedding.class);
        verify(embeddingRepository).save(captor.capture());
        CapabilityEmbedding saved = captor.getValue();
        assertThat(saved.getCapabilityId()).isEqualTo(cap.getId());
        assertThat(saved.getEmbedding()).containsExactly(0.1f, 0.2f, 0.3f);
        assertThat(saved.getModelId()).isEqualTo("text-embedding-3-small");
    }

    @Test
    @DisplayName("updates the existing embedding row rather than inserting a duplicate")
    void updatesExistingEmbedding() {
        Capability cap = capability("Docker Deploy", null);
        CapabilityEmbedding existing = new CapabilityEmbedding();
        existing.setId(UUID.randomUUID());
        existing.setCapabilityId(cap.getId());

        when(embeddingProvider.embed(any())).thenReturn(new float[]{0.9f});
        when(embeddingProvider.modelId()).thenReturn("text-embedding-3-small");
        when(embeddingRepository.findByCapabilityId(cap.getId())).thenReturn(Optional.of(existing));
        when(embeddingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.upsertEmbedding(cap);

        ArgumentCaptor<CapabilityEmbedding> captor = ArgumentCaptor.forClass(CapabilityEmbedding.class);
        verify(embeddingRepository).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(existing.getId());
    }

    @Test
    @DisplayName("embeds name only when description is blank")
    void embedsNameOnlyWhenNoDescription() {
        Capability cap = capability("PostgreSQL Tuning", "");
        when(embeddingProvider.embed(any())).thenReturn(new float[]{0.5f});
        when(embeddingProvider.modelId()).thenReturn("m");
        when(embeddingRepository.findByCapabilityId(any())).thenReturn(Optional.empty());
        when(embeddingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.upsertEmbedding(cap);

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        verify(embeddingProvider).embed(textCaptor.capture());
        assertThat(textCaptor.getValue()).isEqualTo("PostgreSQL Tuning");
    }

    @Test
    @DisplayName("swallows provider failure so the capability write is not lost")
    void swallowsProviderFailure() {
        Capability cap = capability("Flaky Service", "desc");
        when(embeddingProvider.embed(any())).thenThrow(new RuntimeException("OpenAI 503"));

        // Must not throw.
        service.upsertEmbedding(cap);

        verify(embeddingRepository, never()).save(any());
    }
}
