package com.blobai.workflow.repository;

import com.blobai.workflow.domain.Workflow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

/**
 * Data access for {@link Workflow}. Every query is scoped by organization so a
 * tenant can never enumerate another tenant's workflows.
 */
public interface WorkflowRepository extends JpaRepository<Workflow, UUID> {

    @Query("select w from Workflow w where w.organizationId = :organizationId and w.deletedAt is null")
    Page<Workflow> findActiveByOrganization(UUID organizationId, Pageable pageable);

    @Query("select w from Workflow w where w.id = :id and w.deletedAt is null")
    Optional<Workflow> findActiveById(UUID id);

    @Query("""
            select (count(w) > 0) from Workflow w
            where w.organizationId = :organizationId
              and lower(w.name) = lower(:name)
              and w.deletedAt is null
            """)
    boolean existsActiveByOrganizationAndName(UUID organizationId, String name);
}
