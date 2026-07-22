package com.blobai.execution.service;

import com.blobai.agent.service.AgentService;
import com.blobai.capability.domain.Capability;
import com.blobai.capability.service.CapabilityService;
import com.blobai.common.exception.ConflictException;
import com.blobai.common.exception.ResourceNotFoundException;
import com.blobai.common.exception.ValidationException;
import com.blobai.execution.domain.Execution;
import com.blobai.execution.domain.ExecutionStatus;
import com.blobai.execution.dto.CompleteExecutionRequest;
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
 * Execution use cases. Creating an execution validates that the project (and any
 * referenced capability) belongs to the target organization and that the caller
 * is a member, so an execution can never be attributed to, or reference, another
 * tenant's data.
 *
 * <p>Completing an execution is the moment the platform learns: it drives the
 * execution to a terminal state and propagates the outcome to the referenced
 * agent's performance metrics and, when a capability was reused, to that
 * capability's usage history and live metrics.
 */
@Service
public class ExecutionService {

    private final ExecutionRepository executionRepository;
    private final ProjectRepository projectRepository;
    private final AgentService agentService;
    private final CapabilityService capabilityService;
    private final OrganizationAccessService accessService;

    public ExecutionService(ExecutionRepository executionRepository,
                            ProjectRepository projectRepository,
                            AgentService agentService,
                            CapabilityService capabilityService,
                            OrganizationAccessService accessService) {
        this.executionRepository = executionRepository;
        this.projectRepository = projectRepository;
        this.agentService = agentService;
        this.capabilityService = capabilityService;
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

        if (request.capabilityId() != null) {
            // Validates the capability exists and is in the same tenant.
            capabilityService.requireActiveInOrganization(request.capabilityId(), request.organizationId());
        }

        Execution execution = new Execution();
        execution.setOrganizationId(request.organizationId());
        execution.setProjectId(request.projectId());
        execution.setAgentId(request.agentId());
        execution.setCapabilityId(request.capabilityId());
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

    /**
     * Drives an execution to a terminal state and propagates its outcome.
     *
     * <p>Recording is one-shot: an already-terminal execution is rejected so
     * agent and capability metrics can never be double-counted. On completion the
     * agent's performance counters are updated, and when the execution referenced
     * a capability, a usage-history row is written and the capability's metrics
     * are refreshed.
     */
    @Transactional
    public ExecutionResponse complete(UUID executionId, CompleteExecutionRequest request) {
        Execution execution = executionRepository.findByIdScoped(executionId)
                .orElseThrow(() -> ResourceNotFoundException.of("Execution", executionId));
        accessService.assertMember(execution.getOrganizationId());

        if (execution.getStatus().isTerminal()) {
            throw new ConflictException(
                    "Execution %s is already %s and cannot be completed again"
                            .formatted(executionId, execution.getStatus()));
        }

        boolean successful = request.successful();
        execution.setStatus(successful ? ExecutionStatus.SUCCESS : ExecutionStatus.FAILED);
        execution.setSuccessful(successful);
        execution.setDurationMs(request.durationMs());
        if (request.tokenUsage() != null) {
            execution.setTokenUsage(request.tokenUsage());
        }
        execution.setOutput(request.output());
        Execution saved = executionRepository.save(execution);

        if (execution.getAgentId() != null) {
            agentService.recordExecutionOutcome(execution.getAgentId(), successful);
        }

        if (execution.getCapabilityId() != null) {
            Capability capability = capabilityService.requireActiveInOrganization(
                    execution.getCapabilityId(), execution.getOrganizationId());
            long tokensSaved = request.tokensSaved() == null ? 0 : request.tokensSaved();
            capabilityService.recordExecutionUsage(
                    capability, execution.getProjectId(), successful, tokensSaved);
        }

        return ExecutionResponse.from(saved);
    }
}
