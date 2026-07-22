package com.blobai.capability.repository;

import com.blobai.capability.domain.Capability;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Data access for {@link Capability}, always scoped by organization. Provides
 * the lookups the deduplication pipeline relies on: exact normalized-name match
 * and category-restricted candidate retrieval.
 */
public interface CapabilityRepository extends JpaRepository<Capability, UUID> {

    @Query("select c from Capability c where c.id = :id and c.deletedAt is null")
    Optional<Capability> findActiveById(UUID id);

    @Query("""
            select c from Capability c
            where c.organizationId = :organizationId
              and c.normalizedName = :normalizedName
              and c.deletedAt is null
            """)
    Optional<Capability> findActiveByOrganizationAndNormalizedName(UUID organizationId, String normalizedName);

    @Query("""
            select c from Capability c
            where c.organizationId = :organizationId
              and lower(c.category) = lower(:category)
              and c.deletedAt is null
            """)
    List<Capability> findActiveByOrganizationAndCategory(UUID organizationId, String category);

    @Query("select c from Capability c where c.organizationId = :organizationId and c.deletedAt is null")
    Page<Capability> findActiveByOrganization(UUID organizationId, Pageable pageable);

    @Query("""
            select c from Capability c
            where c.organizationId = :organizationId
              and c.deletedAt is null
              and (
                    lower(c.name) like lower(concat('%', :term, '%'))
                 or lower(c.category) like lower(concat('%', :term, '%'))
                 or lower(coalesce(c.description, '')) like lower(concat('%', :term, '%'))
              )
            """)
    Page<Capability> searchActiveByOrganization(UUID organizationId, String term, Pageable pageable);
}
