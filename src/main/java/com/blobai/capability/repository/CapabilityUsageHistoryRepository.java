package com.blobai.capability.repository;

import com.blobai.capability.domain.CapabilityUsageHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CapabilityUsageHistoryRepository extends JpaRepository<CapabilityUsageHistory, UUID> {
}
