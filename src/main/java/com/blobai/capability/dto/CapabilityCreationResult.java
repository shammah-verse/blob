package com.blobai.capability.dto;

import com.blobai.capability.similarity.CapabilitySimilarityChecker.MatchType;

/**
 * Result of a create-capability request. When an equivalent capability already
 * existed, {@code created} is {@code false}, the returned capability is the
 * evolved existing one, and {@code matchType}/{@code similarityScore} explain
 * why a new capability was not minted. This makes the "evolve, don't multiply"
 * behaviour explicit to API consumers.
 */
public record CapabilityCreationResult(
        boolean created,
        CapabilityResponse capability,
        MatchType matchType,
        Double similarityScore
) {
    public static CapabilityCreationResult created(CapabilityResponse capability) {
        return new CapabilityCreationResult(true, capability, null, null);
    }

    public static CapabilityCreationResult evolved(CapabilityResponse capability,
                                                   MatchType matchType,
                                                   double score) {
        return new CapabilityCreationResult(false, capability, matchType, score);
    }
}
