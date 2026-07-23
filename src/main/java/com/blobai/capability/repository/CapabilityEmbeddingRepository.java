package com.blobai.capability.repository;

import com.blobai.capability.domain.CapabilityEmbedding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface CapabilityEmbeddingRepository extends JpaRepository<CapabilityEmbedding, UUID> {

    Optional<CapabilityEmbedding> findByCapabilityId(UUID capabilityId);

    @Modifying
    @Query("DELETE FROM CapabilityEmbedding e WHERE e.capabilityId = :capabilityId")
    void deleteByCapabilityId(UUID capabilityId);
}
