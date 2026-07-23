package com.blobai.workflow.service;

import com.blobai.common.api.PageResponse;
import com.blobai.common.exception.ConflictException;
import com.blobai.common.exception.ResourceNotFoundException;
import com.blobai.common.exception.ValidationException;
import com.blobai.organization.service.OrganizationAccessService;
import com.blobai.workflow.domain.Workflow;
import com.blobai.workflow.domain.WorkflowStep;
import com.blobai.workflow.dto.CreateWorkflowRequest;
import com.blobai.workflow.dto.WorkflowResponse;
import com.blobai.workflow.repository.WorkflowRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Workflow use cases. Like every tenant-scoped domain, each operation first
 * asserts the caller's access to the owning organization, so cross-tenant reads
 * and writes are impossible.
 *
 * <p>This service is deliberately CRUD + reference wiring only. Running a
 * workflow's steps is the responsibility of a future execution engine.
 */
@Service
public class WorkflowService {

    private final WorkflowRepository workflowRepository;
    private final OrganizationAccessService accessService;

    public WorkflowService(WorkflowRepository workflowRepository,
                           OrganizationAccessService accessService) {
        this.workflowRepository = workflowRepository;
        this.accessService = accessService;
    }

    @Transactional
    public WorkflowResponse create(CreateWorkflowRequest request) {
        accessService.assertMember(request.organizationId());

        if (workflowRepository.existsActiveByOrganizationAndName(
                request.organizationId(), request.name())) {
            throw new ConflictException(
                    "A workflow with this name already exists in the organization");
        }

        Workflow workflow = new Workflow();
        workflow.setOrganizationId(request.organizationId());
        workflow.setName(request.name().trim());
        workflow.setDescription(request.description());
        workflow.setSteps(normalizeSteps(request.steps()));

        return WorkflowResponse.from(workflowRepository.save(workflow));
    }

    @Transactional(readOnly = true)
    public PageResponse<WorkflowResponse> listByOrganization(UUID organizationId, Pageable pageable) {
        accessService.assertMember(organizationId);
        return PageResponse.from(
                workflowRepository.findActiveByOrganization(organizationId, pageable),
                WorkflowResponse::from);
    }

    @Transactional(readOnly = true)
    public WorkflowResponse getById(UUID workflowId) {
        Workflow workflow = workflowRepository.findActiveById(workflowId)
                .orElseThrow(() -> ResourceNotFoundException.of("Workflow", workflowId));
        accessService.assertMember(workflow.getOrganizationId());
        return WorkflowResponse.from(workflow);
    }

    /**
     * Validates that a workflow exists, is active and belongs to the given
     * organization. Used when another aggregate (e.g. a capability) references a
     * workflow, so a reference can never cross a tenant boundary.
     *
     * <p>Assumes the caller has already been authorized for {@code organizationId}.
     */
    @Transactional(readOnly = true)
    public Workflow requireActiveInOrganization(UUID workflowId, UUID organizationId) {
        Workflow workflow = workflowRepository.findActiveById(workflowId)
                .orElseThrow(() -> ResourceNotFoundException.of("Workflow", workflowId));
        if (!workflow.getOrganizationId().equals(organizationId)) {
            throw new ValidationException(
                    "Workflow does not belong to the specified organization");
        }
        return workflow;
    }

    /**
     * Returns a defensively-copied step list ordered by the declared step order,
     * so persisted steps are always canonically ordered regardless of submission
     * order. A null step list is treated as an empty workflow.
     */
    private List<WorkflowStep> normalizeSteps(List<WorkflowStep> steps) {
        if (steps == null || steps.isEmpty()) {
            return new ArrayList<>();
        }
        List<WorkflowStep> ordered = new ArrayList<>(steps);
        ordered.sort(Comparator.comparingInt(WorkflowStep::order));
        return ordered;
    }
}
