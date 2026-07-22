package com.blobai.organization.repository;

import com.blobai.organization.domain.Organization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface OrganizationRepository extends JpaRepository<Organization, UUID> {

    @Query("select o from Organization o where o.id = :id and o.deletedAt is null")
    Optional<Organization> findActiveById(UUID id);

    @Query("select (count(o) > 0) from Organization o where lower(o.slug) = lower(:slug) and o.deletedAt is null")
    boolean existsActiveBySlug(String slug);
}
