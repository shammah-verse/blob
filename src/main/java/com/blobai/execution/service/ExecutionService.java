package com.blobai.execution.service;

import com.blobai.agent.service.AgentService;
import com.blobai.common.exception.ResourceNotFoundException;
import com.blobai.common.exception.ValidationException;
import com.blobai.execution.domain.Execution;
import com.blobai.execution.domain.ExecutionStatus;
import com.blobai.execution.dto.CreateExecutionRequest;
import com.blobai.execution.dto.ExecutionResponse;
import com.blobai.execution.repository.ExecutionRepository;
import com.blobai.organization.service.OrganizationAccessService;
import com.blobai.project.domain.Project;
import com.blobai.project.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Execution use cases. Creating an execution validates that the project belongs
 * to the target organization and that the caller is a member, so an execution
 * can never be attributed to a project in another tenant.
 */
@Service
public class ExecutionService {

    private final ExecutionRepository executionRepository;
    private final ProjectRepository projectRepository;
    private final AgentService agentService;
    private final OrganizationAccessService accessService;

    public ExecutionService(ExecutionRepository executionRepository,
                            ProjectRepository projectRepository,
                            AgentService agentService,
                            OrganizationAccessService accessService) {
        this.executionRepository = executionRepository;
        this.projectRepository = projectRepository;
        this.agentService = agentService;
        this.accessService = accessService;
    }

    @Transactional
    public ExecutionResponse create(CreateExecutionRequest request) {
        accessService.assertMember(request.organizationId());

        Project project = projectRepository.findActiveById(request.projectId())
                .orElseThrow(() -> ResourceNotFoundException.of("Project", request.projectId()));
        if (!project.getOrganizationId().equals(request.organizationId())) {
            throw new ValidationException("Project does not belong to the specified organization");
        }

        if (request.agentId() != null) {
            // Validates the agent exists; throws NOT_FOUND otherwise.
            agentService.requireActive(request.agentId());
        }

        Execution execution = new Execution();
        execution.setOrganizationId(request.organizationId());
        execution.setProjectId(request.projectId());
        execution.setAgentId(request.agentId());
        execution.setTaskDescription(request.taskDescription());
        execution.setStatus(ExecutionStatus.PENDING);

        return ExecutionResponse.from(executionRepository.save(execution));
    }

    @Transactional(readOnly = true)
    public ExecutionResponse getById(UUID executionId) {
        Execution execution = executionRepository.findByIdScoped(executionId)
                .orElseThrow(() -> ResourceNotFoundException.of("Execution", executionId));
        accessService.assertMember(execution.getOrganizationId());
        return ExecutionResponse.from(execution);
    }
}
