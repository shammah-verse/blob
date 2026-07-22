package com.blobai.capability.repository;

import com.blobai.capability.domain.CapabilityVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CapabilityVersionRepository extends JpaRepository<CapabilityVersion, UUID> {

    List<CapabilityVersion> findByCapabilityIdOrderByVersionDesc(UUID capabilityId);
}
