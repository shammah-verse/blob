package com.blobai.infrastructure.cache;

import com.blobai.agent.dto.AgentResponse;
import com.blobai.agent.repository.AgentRepository;
import com.blobai.agent.service.AgentService;
import com.blobai.capability.dto.CapabilityResponse;
import com.blobai.capability.repository.CapabilityRepository;
import com.blobai.capability.service.CapabilityQueryCache;
import com.blobai.common.api.PageResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies cache hit and eviction behavior for the hot read paths.
 *
 * <p>Uses an in-memory {@link ConcurrentMapCacheManager} so no Redis or
 * Testcontainers instance is required. The test wires real Spring AOP proxies
 * so {@code @Cacheable} and {@code @CacheEvict} are exercised end-to-end.
 */
@ExtendWith({SpringExtension.class, MockitoExtension.class})
@ContextConfiguration(classes = CachingBehaviorTest.TestConfig.class)
class CachingBehaviorTest {

    @Configuration
    @EnableCaching
    static class TestConfig {
        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager(CacheConfig.AGENTS, CacheConfig.CAPABILITIES);
        }

        // Beans are supplied via field injection from the test; Spring needs
        // them declared here so the proxy is created inside the context.
        @Bean
        AgentRepository agentRepository() {
            return org.mockito.Mockito.mock(AgentRepository.class);
        }

        @Bean
        CapabilityRepository capabilityRepository() {
            return org.mockito.Mockito.mock(CapabilityRepository.class);
        }

        @Bean
        AgentService agentService(AgentRepository agentRepository) {
            return new AgentService(agentRepository);
        }

        @Bean
        CapabilityQueryCache capabilityQueryCache(CapabilityRepository capabilityRepository) {
            return new CapabilityQueryCache(capabilityRepository);
        }
    }

    @org.springframework.beans.factory.annotation.Autowired
    private AgentService agentService;

    @org.springframework.beans.factory.annotation.Autowired
    private CapabilityQueryCache capabilityQueryCache;

    @org.springframework.beans.factory.annotation.Autowired
    private AgentRepository agentRepository;

    @org.springframework.beans.factory.annotation.Autowired
    private CapabilityRepository capabilityRepository;

    @org.springframework.beans.factory.annotation.Autowired
    private CacheManager cacheManager;

    private final Pageable page = PageRequest.of(0, 20);
    private final UUID orgId = UUID.randomUUID();

    @BeforeEach
    void resetState() {
        // Mocks are singleton Spring beans; reset invocation counts and clear
        // caches so each test starts from a clean slate.
        org.mockito.Mockito.reset(agentRepository, capabilityRepository);
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
    }

    @Test
    @DisplayName("agent list is served from cache on second call")
    void agentListCacheHit() {
        when(agentRepository.findAllActive(any())).thenReturn(new PageImpl<>(List.of()));

        agentService.list(page);
        agentService.list(page);

        verify(agentRepository, times(1)).findAllActive(any());
    }

    @Test
    @DisplayName("agent cache is evicted when an execution outcome is recorded")
    void agentCacheEvictedOnWrite() {
        when(agentRepository.findAllActive(any())).thenReturn(new PageImpl<>(List.of()));
        when(agentRepository.findActiveById(any())).thenReturn(
                java.util.Optional.of(agentWithId(UUID.randomUUID())));
        when(agentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        agentService.list(page);                              // populates cache
        agentService.recordExecutionOutcome(UUID.randomUUID(), true); // evicts
        agentService.list(page);                              // must hit DB again

        verify(agentRepository, times(2)).findAllActive(any());
    }

    @Test
    @DisplayName("capability list is served from cache on second call")
    void capabilityListCacheHit() {
        when(capabilityRepository.findActiveByOrganization(any(), any()))
                .thenReturn(new PageImpl<>(List.of()));

        capabilityQueryCache.list(orgId, page);
        capabilityQueryCache.list(orgId, page);

        verify(capabilityRepository, times(1)).findActiveByOrganization(any(), any());
    }

    @Test
    @DisplayName("capability search is served from cache on second call")
    void capabilitySearchCacheHit() {
        when(capabilityRepository.searchActiveByOrganization(any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of()));

        capabilityQueryCache.search(orgId, "jwt", page);
        capabilityQueryCache.search(orgId, "jwt", page);

        verify(capabilityRepository, times(1)).searchActiveByOrganization(any(), any(), any());
    }

    @Test
    @DisplayName("different org IDs produce independent cache entries")
    void capabilityListIsolatedByOrg() {
        when(capabilityRepository.findActiveByOrganization(any(), any()))
                .thenReturn(new PageImpl<>(List.of()));

        UUID orgA = UUID.randomUUID();
        UUID orgB = UUID.randomUUID();

        capabilityQueryCache.list(orgA, page);
        capabilityQueryCache.list(orgB, page);

        verify(capabilityRepository, times(2)).findActiveByOrganization(any(), any());
    }

    // ---- helpers ----

    private com.blobai.agent.domain.Agent agentWithId(UUID id) {
        com.blobai.agent.domain.Agent a = new com.blobai.agent.domain.Agent();
        a.setId(id);
        a.setTotalExecutions(0);
        a.setSuccessfulExecutions(0);
        a.setSuccessRate(0.0);
        return a;
    }
}
