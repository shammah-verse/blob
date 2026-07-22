package com.blobai.capability.service;

import com.blobai.capability.domain.Capability;
import com.blobai.capability.domain.CapabilityVersion;
import com.blobai.capability.dto.CapabilityCreationResult;
import com.blobai.capability.dto.CreateCapabilityRequest;
import com.blobai.capability.repository.CapabilityRepository;
import com.blobai.capability.repository.CapabilityVersionRepository;
import com.blobai.capability.similarity.CapabilityNameNormalizer;
import com.blobai.capability.similarity.LexicalCapabilitySimilarityChecker;
import com.blobai.organization.service.OrganizationAccessService;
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
    private OrganizationAccessService accessService;

    private CapabilityService service;

    private final UUID organizationId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new CapabilityService(
                capabilityRepository,
                versionRepository,
                new LexicalCapabilitySimilarityChecker(),
                accessService);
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
}
