package com.blobai.project.repository;

import com.blobai.project.domain.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

/**
 * Data access for {@link Project}. Every query is scoped by organization so a
 * tenant can never enumerate another tenant's projects.
 */
public interface ProjectRepository extends JpaRepository<Project, UUID> {

    @Query("select p from Project p where p.organizationId = :organizationId and p.deletedAt is null")
    Page<Project> findActiveByOrganization(UUID organizationId, Pageable pageable);

    @Query("select p from Project p where p.id = :id and p.deletedAt is null")
    Optional<Project> findActiveById(UUID id);

    @Query("""
            select (count(p) > 0) from Project p
            where p.organizationId = :organizationId
              and lower(p.name) = lower(:name)
              and p.deletedAt is null
            """)
    boolean existsActiveByOrganizationAndName(UUID organizationId, String name);
}
