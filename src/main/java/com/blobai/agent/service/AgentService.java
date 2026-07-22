package com.blobai.agent.service;

import com.blobai.agent.domain.Agent;
import com.blobai.agent.dto.AgentResponse;
import com.blobai.agent.repository.AgentRepository;
import com.blobai.common.api.PageResponse;
import com.blobai.common.exception.ResourceNotFoundException;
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

    @Transactional(readOnly = true)
    public PageResponse<AgentResponse> list(Pageable pageable) {
        return PageResponse.from(agentRepository.findAllActive(pageable), AgentResponse::from);
    }

    @Transactional(readOnly = true)
    public Agent requireActive(UUID agentId) {
        return agentRepository.findActiveById(agentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Agent", agentId));
    }
}
