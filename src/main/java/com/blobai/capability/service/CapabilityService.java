package com.blobai.capability.service;

import com.blobai.capability.domain.Capability;
import com.blobai.capability.domain.CapabilityUsageHistory;
import com.blobai.capability.domain.CapabilityVersion;
import com.blobai.capability.dto.CapabilityCreationResult;
import com.blobai.capability.dto.CapabilityResponse;
import com.blobai.capability.dto.CreateCapabilityRequest;
import com.blobai.capability.repository.CapabilityRepository;
import com.blobai.capability.repository.CapabilityUsageHistoryRepository;
import com.blobai.capability.repository.CapabilityVersionRepository;
import com.blobai.capability.similarity.CapabilityNameNormalizer;
import com.blobai.capability.similarity.CapabilitySimilarityChecker;
import com.blobai.capability.similarity.CapabilitySimilarityChecker.SimilarityMatch;
import com.blobai.common.api.PageResponse;
import com.blobai.common.exception.ResourceNotFoundException;
import com.blobai.common.exception.ValidationException;
import com.blobai.infrastructure.cache.CacheConfig;
import com.blobai.organization.service.OrganizationAccessService;
import com.blobai.workflow.service.WorkflowService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Capability use cases, including the deduplication pipeline that protects the
 * platform's core IP.
 *
 * <p>Capabilities evolve rather than multiply. Before creating one, the service:
 * <ol>
 *   <li>gathers same-category candidates (falling back to an exact
 *       normalized-name lookup across categories),</li>
 *   <li>asks the {@link CapabilitySimilarityChecker} for the best match,</li>
 *   <li>if a match is found, evolves that capability (bumps usage, refreshes
 *       metrics, versions meaningful description changes) instead of inserting a
 *       duplicate.</li>
 * </ol>
 * The per-tenant unique index on {@code normalized_name} is the final backstop
 * against races.
 */
@Service
public class CapabilityService {

    private final CapabilityRepository capabilityRepository;
    private final CapabilityVersionRepository versionRepository;
    private final CapabilityUsageHistoryRepository usageHistoryRepository;
    private final CapabilitySimilarityChecker similarityChecker;
    private final OrganizationAccessService accessService;
    private final WorkflowService workflowService;
    private final CapabilityQueryCache queryCache;
    private final Optional<CapabilityEmbeddingService> embeddingService;

    public CapabilityService(CapabilityRepository capabilityRepository,
                             CapabilityVersionRepository versionRepository,
                             CapabilityUsageHistoryRepository usageHistoryRepository,
                             CapabilitySimilarityChecker similarityChecker,
                             OrganizationAccessService accessService,
                             WorkflowService workflowService,
                             CapabilityQueryCache queryCache,
                             Optional<CapabilityEmbeddingService> embeddingService) {
        this.capabilityRepository = capabilityRepository;
        this.versionRepository = versionRepository;
        this.usageHistoryRepository = usageHistoryRepository;
        this.similarityChecker = similarityChecker;
        this.accessService = accessService;
        this.workflowService = workflowService;
        this.queryCache = queryCache;
        this.embeddingService = embeddingService;
    }

    @CacheEvict(cacheNames = CacheConfig.CAPABILITIES, allEntries = true)
    @Transactional
    public CapabilityCreationResult create(CreateCapabilityRequest request) {
        accessService.assertMember(request.organizationId());

        if (request.workflowId() != null) {
            // A referenced workflow must exist and belong to the same tenant.
            workflowService.requireActiveInOrganization(
                    request.workflowId(), request.organizationId());
        }

        List<Capability> candidates = collectCandidates(
                request.organizationId(), request.name(), request.category());

        return similarityChecker.findBestMatch(request.name(), request.category(), candidates)
                .map(match -> evolve(match, request))
                .orElseGet(() -> insertNew(request));
    }

    /**
     * Candidate set for similarity comparison: all active capabilities in the
     * same category, plus any exact normalized-name match regardless of category
     * (a rename into a new category should still be detected).
     */
    private List<Capability> collectCandidates(UUID organizationId, String name, String category) {
        List<Capability> candidates = new ArrayList<>(
                capabilityRepository.findActiveByOrganizationAndCategory(organizationId, category));

        String normalized = CapabilityNameNormalizer.normalize(name);
        capabilityRepository
                .findActiveByOrganizationAndNormalizedName(organizationId, normalized)
                .filter(match -> candidates.stream().noneMatch(c -> c.getId().equals(match.getId())))
                .ifPresent(candidates::add);

        return candidates;
    }

    private CapabilityCreationResult insertNew(CreateCapabilityRequest request) {
        Capability capability = new Capability();
        capability.setOrganizationId(request.organizationId());
        capability.setName(request.name().trim());
        capability.setNormalizedName(CapabilityNameNormalizer.normalize(request.name()));
        capability.setCategory(request.category().trim());
        capability.setDescription(request.description());
        capability.setWorkflowId(request.workflowId());
        capability.setCurrentVersion(1);

        Capability saved;
        try {
            saved = capabilityRepository.saveAndFlush(capability);
        } catch (DataIntegrityViolationException ex) {
            // Lost a race on the unique index: another request created the
            // equivalent capability. Re-resolve and evolve it instead.
            Capability existing = capabilityRepository
                    .findActiveByOrganizationAndNormalizedName(
                            request.organizationId(), capability.getNormalizedName())
                    .orElseThrow(() -> ex);
            return evolve(new SimilarityMatch(existing, 1.0,
                    CapabilitySimilarityChecker.MatchType.EXACT_NAME), request);
        }

        writeVersion(saved, "Initial capability definition");
        embeddingService.ifPresent(svc -> svc.upsertEmbedding(saved));
        return CapabilityCreationResult.created(CapabilityResponse.from(saved));
    }

    /**
     * Evolves an existing capability: records another usage and, when the
     * incoming description is a meaningful change, bumps the version and writes a
     * new version row. Metrics accumulate rather than reset.
     */
    private CapabilityCreationResult evolve(SimilarityMatch match, CreateCapabilityRequest request) {
        Capability capability = match.capability();
        capability.setUsageCount(capability.getUsageCount() + 1);

        boolean meaningfulChange = isMeaningfulImprovement(capability, request);
        if (meaningfulChange) {
            capability.setCurrentVersion(capability.getCurrentVersion() + 1);
            if (request.description() != null && !request.description().isBlank()) {
                capability.setDescription(request.description());
            }
            if (request.workflowId() != null) {
                capability.setWorkflowId(request.workflowId());
            }
        }

        Capability saved = capabilityRepository.save(capability);
        if (meaningfulChange) {
            writeVersion(saved, "Evolved via equivalent capability submission");
            // Re-embed only when the semantic content actually changed.
            embeddingService.ifPresent(svc -> svc.upsertEmbedding(saved));
        }
        return CapabilityCreationResult.evolved(
                CapabilityResponse.from(saved), match.type(), match.score());
    }

    /**
     * A submission is a meaningful improvement when it introduces a non-empty
     * description that differs from what is stored, or attaches a workflow the
     * capability did not previously have.
     */
    private boolean isMeaningfulImprovement(Capability existing, CreateCapabilityRequest request) {
        boolean newDescription = request.description() != null
                && !request.description().isBlank()
                && !request.description().equals(existing.getDescription());
        boolean newWorkflow = request.workflowId() != null
                && !request.workflowId().equals(existing.getWorkflowId());
        return newDescription || newWorkflow;
    }

    private void writeVersion(Capability capability, String changeSummary) {
        CapabilityVersion version = new CapabilityVersion();
        version.setCapabilityId(capability.getId());
        version.setVersion(capability.getCurrentVersion());
        version.setDescription(capability.getDescription());
        version.setChangeSummary(changeSummary);
        version.setSuccessRate(capability.getSuccessRate());
        versionRepository.save(version);
    }

    /**
     * Lists a tenant's capabilities. Authorization is enforced on every call
     * before delegating to the cache-backed query component, so a cache hit can
     * never serve data to a non-member.
     */
    @Transactional(readOnly = true)
    public PageResponse<CapabilityResponse> list(UUID organizationId, Pageable pageable) {
        accessService.assertMember(organizationId);
        return queryCache.list(organizationId, pageable);
    }

    /**
     * Searches a tenant's capabilities. Authorization is enforced before the
     * cache-backed query so a cache hit cannot bypass the tenant guard.
     */
    @Transactional(readOnly = true)
    public PageResponse<CapabilityResponse> search(UUID organizationId, String query, Pageable pageable) {
        accessService.assertMember(organizationId);
        String term = query == null ? "" : query.trim();
        return queryCache.search(organizationId, term, pageable);
    }

    @Transactional(readOnly = true)
    public CapabilityResponse getById(UUID capabilityId) {
        Capability capability = capabilityRepository.findActiveById(capabilityId)
                .orElseThrow(() -> ResourceNotFoundException.of("Capability", capabilityId));
        accessService.assertMember(capability.getOrganizationId());
        return CapabilityResponse.from(capability);
    }

    /**
     * Validates that a capability exists, is active and belongs to the given
     * organization. Used when another aggregate (e.g. an execution) references a
     * capability, so a reference can never cross a tenant boundary.
     *
     * <p>Assumes the caller has already been authorized for {@code organizationId}.
     */
    @Transactional(readOnly = true)
    public Capability requireActiveInOrganization(UUID capabilityId, UUID organizationId) {
        Capability capability = capabilityRepository.findActiveById(capabilityId)
                .orElseThrow(() -> ResourceNotFoundException.of("Capability", capabilityId));
        if (!capability.getOrganizationId().equals(organizationId)) {
            throw new ValidationException("Capability does not belong to the specified organization");
        }
        return capability;
    }

    /**
     * Records one reuse of a capability and refreshes its live metrics.
     *
     * <p>Appends a {@link CapabilityUsageHistory} row (capturing the outcome and,
     * on success, the tokens saved), then recomputes {@code success_rate} and
     * {@code token_savings} from the full history so those values always reconcile
     * with the append-only record. {@code usage_count} is incremented by one,
     * consistent with how authoring an equivalent capability counts as a use.
     *
     * <p>Callers must invoke this exactly once per execution completion; the
     * execution lifecycle guard (terminal state is set once) enforces that.
     */
    @CacheEvict(cacheNames = CacheConfig.CAPABILITIES, allEntries = true)
    @Transactional
    public void recordExecutionUsage(Capability capability, UUID projectId,
                                     boolean successful, long tokensSaved) {
        CapabilityUsageHistory history = new CapabilityUsageHistory();
        history.setCapabilityId(capability.getId());
        history.setProjectId(projectId);
        history.setSuccessful(successful);
        history.setTokensSaved(successful ? Math.max(tokensSaved, 0) : 0);
        usageHistoryRepository.saveAndFlush(history);

        long total = usageHistoryRepository.countByCapabilityId(capability.getId());
        long succeeded = usageHistoryRepository.countByCapabilityIdAndSuccessfulTrue(capability.getId());
        long savings = usageHistoryRepository.sumTokensSavedByCapabilityId(capability.getId());

        capability.setUsageCount(capability.getUsageCount() + 1);
        capability.setSuccessRate(total == 0 ? 0.0 : (double) succeeded / total);
        capability.setTokenSavings(savings);
        capabilityRepository.save(capability);
    }
}
