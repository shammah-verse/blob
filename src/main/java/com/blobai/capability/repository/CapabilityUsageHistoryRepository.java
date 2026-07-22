package com.blobai.capability.repository;

import com.blobai.capability.domain.CapabilityUsageHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

/**
 * Data access for {@link CapabilityUsageHistory}. Beyond persistence, exposes the
 * aggregates a capability's live metrics ({@code success_rate}, {@code
 * token_savings}) are recomputed from, so those metrics always reflect the
 * append-only usage record.
 */
public interface CapabilityUsageHistoryRepository extends JpaRepository<CapabilityUsageHistory, UUID> {

    /** Total recorded reuses of the capability. */
    long countByCapabilityId(UUID capabilityId);

    /** Reuses that succeeded — the numerator of the capability's success rate. */
    long countByCapabilityIdAndSuccessfulTrue(UUID capabilityId);

    /** Cumulative tokens saved across all recorded reuses of the capability. */
    @Query("""
            select coalesce(sum(h.tokensSaved), 0)
            from CapabilityUsageHistory h
            where h.capabilityId = :capabilityId
            """)
    long sumTokensSavedByCapabilityId(UUID capabilityId);
}
