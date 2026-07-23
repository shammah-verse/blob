package com.blobai.capability.service;

import com.blobai.capability.domain.Capability;
import com.blobai.capability.domain.CapabilityUsageHistory;
import com.blobai.capability.domain.CapabilityVersion;
import com.blobai.capability.dto.CapabilityCreationResult;
import com.blobai.capability.dto.CreateCapabilityRequest;
import com.blobai.capability.repository.CapabilityRepository;
import com.blobai.capability.repository.CapabilityUsageHistoryRepository;
import com.blobai.capability.repository.CapabilityVersionRepository;
import com.blobai.capability.similarity.CapabilityNameNormalizer;
import com.blobai.capability.similarity.LexicalCapabilitySimilarityChecker;
import com.blobai.organization.service.OrganizationAccessService;
import com.blobai.workflow.service.WorkflowService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Exercises the capability deduplication pipeline: new capabilities are
 * inserted, but equivalent submissions evolve the existing capability instead
 * of creating a duplicate.
 */
@ExtendWith(MockitoExtension.class)
class CapabilityServiceTest {

    @Mock
    private CapabilityRepository capabilityRepository;
    @Mock
    private CapabilityVersionRepository versionRepository;
    @Mock
    private CapabilityUsageHistoryRepository usageHistoryRepository;
    @Mock
    private OrganizationAccessService accessService;
    @Mock
    private WorkflowService workflowService;
    @Mock
    private CapabilityQueryCache queryCache;

    private CapabilityService service;

    private final UUID organizationId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new CapabilityService(
                capabilityRepository,
                versionRepository,
                usageHistoryRepository,
                new LexicalCapabilitySimilarityChecker(),
                accessService,
                workflowService,
                queryCache,
                Optional.empty());
    }

    private CreateCapabilityRequest request(String name, String category, String description) {
        return new CreateCapabilityRequest(organizationId, name, category, description, null);
    }

    @Test
    @DisplayName("creates a new capability when nothing similar exists")
    void createsNewCapability() {
        when(capabilityRepository.findActiveByOrganizationAndCategory(organizationId, "SECURITY"))
                .thenReturn(List.of());
        when(capabilityRepository.findActiveByOrganizationAndNormalizedName(eq(organizationId), any()))
                .thenReturn(Optional.empty());
        when(capabilityRepository.saveAndFlush(any(Capability.class))).thenAnswer(inv -> {
            Capability c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        CapabilityCreationResult result = service.create(
                request("Spring Boot JWT Authentication", "SECURITY", "Adds JWT auth"));

        assertThat(result.created()).isTrue();
        assertThat(result.capability().version()).isEqualTo(1);
        verify(capabilityRepository).saveAndFlush(any(Capability.class));
        verify(versionRepository).save(any(CapabilityVersion.class));
    }

    @Test
    @DisplayName("evolves the existing capability for an equivalent reworded submission")
    void evolvesInsteadOfDuplicating() {
        Capability existing = new Capability();
        existing.setId(UUID.randomUUID());
        existing.setOrganizationId(organizationId);
        existing.setName("Spring Boot JWT Authentication");
        existing.setNormalizedName(
                CapabilityNameNormalizer.normalize("Spring Boot JWT Authentication"));
        existing.setCategory("SECURITY");
        existing.setUsageCount(3);
        existing.setCurrentVersion(1);

        when(capabilityRepository.findActiveByOrganizationAndCategory(organizationId, "SECURITY"))
                .thenReturn(List.of(existing));
        when(capabilityRepository.save(any(Capability.class))).thenAnswer(inv -> inv.getArgument(0));

        CapabilityCreationResult result = service.create(
                request("JWT Authentication with Spring Security", "SECURITY", null));

        assertThat(result.created()).isFalse();
        assertThat(result.capability().usageCount()).isEqualTo(4);
        // No new row was inserted.
        verify(capabilityRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("versions the capability when a meaningful description improvement arrives")
    void versionsOnMeaningfulImprovement() {
        Capability existing = new Capability();
        existing.setId(UUID.randomUUID());
        existing.setOrganizationId(organizationId);
        existing.setName("Docker Deployment");
        existing.setNormalizedName(CapabilityNameNormalizer.normalize("Docker Deployment"));
        existing.setCategory("DEVOPS");
        existing.setDescription("Basic container deployment");
        existing.setCurrentVersion(2);

        when(capabilityRepository.findActiveByOrganizationAndCategory(organizationId, "DEVOPS"))
                .thenReturn(List.of(existing));
        when(capabilityRepository.save(any(Capability.class))).thenAnswer(inv -> inv.getArgument(0));

        CapabilityCreationResult result = service.create(
                request("Docker Deployment", "DEVOPS",
                        "Multi-stage build with health checks and rollback"));

        assertThat(result.created()).isFalse();
        assertThat(result.capability().version()).isEqualTo(3);

        ArgumentCaptor<CapabilityVersion> versionCaptor = ArgumentCaptor.forClass(CapabilityVersion.class);
        verify(versionRepository).save(versionCaptor.capture());
        assertThat(versionCaptor.getValue().getVersion()).isEqualTo(3);
    }

    @Test
    @DisplayName("records usage exactly once and recomputes metrics from aggregated history")
    void recordExecutionUsage_aggregatesMetrics() {
        Capability capability = new Capability();
        capability.setId(UUID.randomUUID());
        capability.setOrganizationId(organizationId);
        capability.setUsageCount(4);
        capability.setSuccessRate(1.0);
        capability.setTokenSavings(100);

        UUID capabilityId = capability.getId();
        // History after this reuse: 5 total, 4 successful, 620 tokens saved.
        when(usageHistoryRepository.countByCapabilityId(capabilityId)).thenReturn(5L);
        when(usageHistoryRepository.countByCapabilityIdAndSuccessfulTrue(capabilityId)).thenReturn(4L);
        when(usageHistoryRepository.sumTokensSavedByCapabilityId(capabilityId)).thenReturn(620L);
        when(capabilityRepository.save(any(Capability.class))).thenAnswer(inv -> inv.getArgument(0));

        service.recordExecutionUsage(capability, UUID.randomUUID(), true, 120);

        // Exactly one history row written for this reuse.
        ArgumentCaptor<CapabilityUsageHistory> historyCaptor =
                ArgumentCaptor.forClass(CapabilityUsageHistory.class);
        verify(usageHistoryRepository, times(1)).saveAndFlush(historyCaptor.capture());
        assertThat(historyCaptor.getValue().isSuccessful()).isTrue();
        assertThat(historyCaptor.getValue().getTokensSaved()).isEqualTo(120);

        assertThat(capability.getUsageCount()).isEqualTo(5);
        assertThat(capability.getSuccessRate()).isEqualTo(4.0 / 5.0);
        assertThat(capability.getTokenSavings()).isEqualTo(620);
    }

    @Test
    @DisplayName("a failed reuse is recorded with zero tokens saved")
    void recordExecutionUsage_failureSavesNoTokens() {
        Capability capability = new Capability();
        capability.setId(UUID.randomUUID());
        capability.setOrganizationId(organizationId);

        UUID capabilityId = capability.getId();
        when(usageHistoryRepository.countByCapabilityId(capabilityId)).thenReturn(1L);
        when(usageHistoryRepository.countByCapabilityIdAndSuccessfulTrue(capabilityId)).thenReturn(0L);
        when(usageHistoryRepository.sumTokensSavedByCapabilityId(capabilityId)).thenReturn(0L);
        when(capabilityRepository.save(any(Capability.class))).thenAnswer(inv -> inv.getArgument(0));

        service.recordExecutionUsage(capability, null, false, 999);

        ArgumentCaptor<CapabilityUsageHistory> historyCaptor =
                ArgumentCaptor.forClass(CapabilityUsageHistory.class);
        verify(usageHistoryRepository).saveAndFlush(historyCaptor.capture());
        assertThat(historyCaptor.getValue().isSuccessful()).isFalse();
        assertThat(historyCaptor.getValue().getTokensSaved()).isZero();

        assertThat(capability.getSuccessRate()).isZero();
    }
}
