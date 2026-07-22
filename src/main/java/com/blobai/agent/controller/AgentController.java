package com.blobai.agent.controller;

import com.blobai.agent.dto.AgentResponse;
import com.blobai.agent.service.AgentService;
import com.blobai.common.api.ApiResponse;
import com.blobai.common.api.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @GetMapping
    public ApiResponse<PageResponse<AgentResponse>> list(Pageable pageable) {
        return ApiResponse.success(agentService.list(pageable));
    }
}
