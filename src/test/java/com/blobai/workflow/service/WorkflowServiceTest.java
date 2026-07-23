package com.blobai.workflow.service;

import com.blobai.common.exception.ConflictException;
import com.blobai.common.exception.ResourceNotFoundException;
import com.blobai.common.exception.ValidationException;
import com.blobai.organization.service.OrganizationAccessService;
import com.blobai.workflow.domain.Workflow;
import com.blobai.workflow.domain.WorkflowStep;
import com.blobai.workflow.dto.CreateWorkflowRequest;
import com.blobai.workflow.dto.WorkflowResponse;
import com.blobai.workflow.repository.WorkflowRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Exercises workflow CRUD use cases: tenant-guarded creation with name-conflict
 * rejection, canonical step ordering, and the cross-aggregate reference guard.
 */
@ExtendWith(MockitoExtension.class)
class WorkflowServiceTest {

    @Mock
    private WorkflowRepository workflowRepository;
    @Mock
    private OrganizationAccessService accessService;

    private WorkflowService service;

    private final UUID organizationId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new WorkflowService(workflowRepository, accessService);
    }

    @Test
    @DisplayName("creates a workflow with steps canonically ordered by declared order")
    void createsWorkflowWithOrderedSteps() {
        CreateWorkflowRequest request = new CreateWorkflowRequest(
                organizationId, "Spring Boot JWT", "Adds JWT auth",
                List.of(
                        new WorkflowStep(2, "add dependencies", null),
                        new WorkflowStep(1, "analyze project", null),
                        new WorkflowStep(3, "configure security", null)));

        when(workflowRepository.existsActiveByOrganizationAndName(organizationId, "Spring Boot JWT"))
                .thenReturn(false);
        when(workflowRepository.save(any(Workflow.class))).thenAnswer(inv -> {
            Workflow w = inv.getArgument(0);
            w.setId(UUID.randomUUID());
            return w;
        });

        WorkflowResponse result = service.create(request);

        assertThat(result.steps()).extracting(WorkflowStep::order).containsExactly(1, 2, 3);
        assertThat(result.steps()).extracting(WorkflowStep::name)
                .containsExactly("analyze project", "add dependencies", "configure security");
        verify(accessService).assertMember(organizationId);
    }

    @Test
    @DisplayName("rejects a duplicate active workflow name in the same organization")
    void rejectsDuplicateName() {
        CreateWorkflowRequest request = new CreateWorkflowRequest(
                organizationId, "Spring Boot JWT", null, null);

        when(workflowRepository.existsActiveByOrganizationAndName(organizationId, "Spring Boot JWT"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ConflictException.class);
        verify(workflowRepository, never()).save(any());
    }

    @Test
    @DisplayName("treats a null step list as an empty workflow")
    void nullStepsBecomeEmpty() {
        CreateWorkflowRequest request = new CreateWorkflowRequest(
                organizationId, "Empty", null, null);

        when(workflowRepository.existsActiveByOrganizationAndName(organizationId, "Empty"))
                .thenReturn(false);
        when(workflowRepository.save(any(Workflow.class))).thenAnswer(inv -> inv.getArgument(0));

        WorkflowResponse result = service.create(request);

        assertThat(result.steps()).isEmpty();
    }

    @Test
    @DisplayName("requireActiveInOrganization rejects a workflow from another tenant")
    void referenceGuardRejectsForeignWorkflow() {
        UUID workflowId = UUID.randomUUID();
        Workflow foreign = new Workflow();
        foreign.setId(workflowId);
        foreign.setOrganizationId(UUID.randomUUID());

        when(workflowRepository.findActiveById(workflowId)).thenReturn(Optional.of(foreign));

        assertThatThrownBy(() -> service.requireActiveInOrganization(workflowId, organizationId))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("getById throws when the workflow does not exist")
    void getByIdMissing() {
        UUID workflowId = UUID.randomUUID();
        when(workflowRepository.findActiveById(workflowId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(workflowId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
