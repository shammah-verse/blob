package com.blobai.agent.service;

import com.blobai.agent.domain.Agent;
import com.blobai.agent.dto.AgentResponse;
import com.blobai.agent.repository.AgentRepository;
import com.blobai.common.api.PageResponse;
import com.blobai.common.exception.ResourceNotFoundException;
import com.blobai.infrastructure.cache.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Read access to the platform's specialized agents. Agents are global, so any
 * authenticated user may list them; there is no tenant scoping here.
 */
@Service
public class AgentService {

    private final AgentRepository agentRepository;

    public AgentService(AgentRepository agentRepository) {
        this.agentRepository = agentRepository;
    }

    @Cacheable(cacheNames = CacheConfig.AGENTS,
            key = "'page:' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    @Transactional(readOnly = true)
    public PageResponse<AgentResponse> list(Pageable pageable) {
        return PageResponse.from(agentRepository.findAllActive(pageable), AgentResponse::from);
    }

    @Transactional(readOnly = true)
    public Agent requireActive(UUID agentId) {
        return agentRepository.findActiveById(agentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Agent", agentId));
    }

    /**
     * Attributes a completed execution to an agent, updating its cumulative
     * performance counters and cached success rate. Called once per execution
     * completion; the execution lifecycle guard ensures it is not double-counted.
     */
    @CacheEvict(cacheNames = CacheConfig.AGENTS, allEntries = true)
    @Transactional
    public void recordExecutionOutcome(UUID agentId, boolean successful) {
        Agent agent = requireActive(agentId);
        agent.setTotalExecutions(agent.getTotalExecutions() + 1);
        if (successful) {
            agent.setSuccessfulExecutions(agent.getSuccessfulExecutions() + 1);
        }
        agent.recalculateSuccessRate();
        agentRepository.save(agent);
    }
}
