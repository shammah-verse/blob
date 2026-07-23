package com.blobai.capability.service;

import com.blobai.capability.dto.CapabilityResponse;
import com.blobai.capability.repository.CapabilityRepository;
import com.blobai.common.api.PageResponse;
import com.blobai.infrastructure.cache.CacheConfig;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import org.springframework.data.domain.Pageable;

/**
 * Cache-backed read queries for capabilities.
 *
 * <p>Extracted into a separate Spring bean so that {@link CapabilityService}
 * can call these methods through the proxy (avoiding the Spring AOP
 * self-invocation limitation). Authorization is always enforced by the calling
 * service before this bean is consulted, so a cache hit can never bypass the
 * tenant guard.
 */
@Component
public class CapabilityQueryCache {

    private final CapabilityRepository capabilityRepository;

    public CapabilityQueryCache(CapabilityRepository capabilityRepository) {
        this.capabilityRepository = capabilityRepository;
    }

    @Cacheable(cacheNames = CacheConfig.CAPABILITIES,
            key = "'list:' + #organizationId + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    @Transactional(readOnly = true)
    public PageResponse<CapabilityResponse> list(UUID organizationId, Pageable pageable) {
        return PageResponse.from(
                capabilityRepository.findActiveByOrganization(organizationId, pageable),
                CapabilityResponse::from);
    }

    @Cacheable(cacheNames = CacheConfig.CAPABILITIES,
            key = "'search:' + #organizationId + ':' + #term + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    @Transactional(readOnly = true)
    public PageResponse<CapabilityResponse> search(UUID organizationId, String term, Pageable pageable) {
        return PageResponse.from(
                capabilityRepository.searchActiveByOrganization(organizationId, term, pageable),
                CapabilityResponse::from);
    }
}
