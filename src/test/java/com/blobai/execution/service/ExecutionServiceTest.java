package com.blobai.execution.service;

import com.blobai.agent.service.AgentService;
import com.blobai.capability.domain.Capability;
import com.blobai.capability.service.CapabilityService;
import com.blobai.common.exception.ConflictException;
import com.blobai.execution.domain.Execution;
import com.blobai.execution.domain.ExecutionStatus;
import com.blobai.execution.dto.CompleteExecutionRequest;
import com.blobai.execution.repository.ExecutionRepository;
import com.blobai.organization.service.OrganizationAccessService;
import com.blobai.project.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExecutionServiceTest {

    @Mock private ExecutionRepository executionRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private AgentService agentService;
    @Mock private CapabilityService capabilityService;
    @Mock private OrganizationAccessService accessService;

    private ExecutionService service;

    private final UUID orgId = UUID.randomUUID();
    private final UUID agentId = UUID.randomUUID();
    private final UUID capabilityId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new ExecutionService(
                executionRepository, projectRepository,
                agentService, capabilityService, accessService);
    }

    private Execution pendingExecution() {
        Execution e = new Execution();
        e.setId(UUID.randomUUID());
        e.setOrganizationId(orgId);
        e.setProjectId(projectId);
        e.setAgentId(agentId);
        e.setCapabilityId(capabilityId);
        e.setTaskDescription("task");
        e.setStatus(ExecutionStatus.PENDING);
        return e;
    }

    @Test
    @DisplayName("completing a successful execution updates agent metrics and records capability usage")
    void completeSuccessful_updatesAgentAndCapabilityMetrics() {
        Execution execution = pendingExecution();
        when(executionRepository.findByIdScoped(execution.getId())).thenReturn(Optional.of(execution));
        when(executionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Capability capability = new Capability();
        capability.setId(capabilityId);
        capability.setOrganizationId(orgId);
        when(capabilityService.requireActiveInOrganization(capabilityId, orgId)).thenReturn(capability);

        CompleteExecutionRequest request = new CompleteExecutionRequest(true, 1500L, 200L, 50L, "done");

        var response = service.complete(execution.getId(), request);

        assertThat(response.status()).isEqualTo(ExecutionStatus.SUCCESS);
        assertThat(response.successful()).isTrue();
        assertThat(response.durationMs()).isEqualTo(1500L);

        verify(agentService).recordExecutionOutcome(agentId, true);
        verify(capabilityService).recordExecutionUsage(capability, projectId, true, 50L);
    }

    @Test
    @DisplayName("completing a failed execution records failure; no token savings attributed")
    void completeFailed_recordsFailureWithoutTokenSavings() {
        Execution execution = pendingExecution();
        when(executionRepository.findByIdScoped(execution.getId())).thenReturn(Optional.of(execution));
        when(executionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Capability capability = new Capability();
        capability.setId(capabilityId);
        capability.setOrganizationId(orgId);
        when(capabilityService.requireActiveInOrganization(capabilityId, orgId)).thenReturn(capability);

        CompleteExecutionRequest request = new CompleteExecutionRequest(false, 800L, 100L, 0L, null);

        var response = service.complete(execution.getId(), request);

        assertThat(response.status()).isEqualTo(ExecutionStatus.FAILED);
        assertThat(response.successful()).isFalse();

        verify(agentService).recordExecutionOutcome(agentId, false);
        verify(capabilityService).recordExecutionUsage(capability, projectId, false, 0L);
    }

    @Test
    @DisplayName("completing an already-terminal execution throws ConflictException")
    void completeTerminal_throwsConflict() {
        Execution execution = pendingExecution();
        execution.setStatus(ExecutionStatus.SUCCESS);
        when(executionRepository.findByIdScoped(execution.getId())).thenReturn(Optional.of(execution));

        CompleteExecutionRequest request = new CompleteExecutionRequest(true, 100L, 10L, 5L, null);

        assertThatThrownBy(() -> service.complete(execution.getId(), request))
                .isInstanceOf(ConflictException.class);

        verify(executionRepository, never()).save(any());
        verify(agentService, never()).recordExecutionOutcome(any(), any(Boolean.class));
        verify(capabilityService, never()).recordExecutionUsage(any(), any(), any(Boolean.class), any(Long.class));
    }

    @Test
    @DisplayName("completing an execution without an agent skips agent metric update")
    void completeWithoutAgent_skipsAgentMetrics() {
        Execution execution = pendingExecution();
        execution.setAgentId(null);
        execution.setCapabilityId(null);
        when(executionRepository.findByIdScoped(execution.getId())).thenReturn(Optional.of(execution));
        when(executionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CompleteExecutionRequest request = new CompleteExecutionRequest(true, 500L, 0L, 0L, null);

        service.complete(execution.getId(), request);

        verify(agentService, never()).recordExecutionOutcome(any(), any(Boolean.class));
        verify(capabilityService, never()).recordExecutionUsage(any(), any(), any(Boolean.class), any(Long.class));
    }
}
