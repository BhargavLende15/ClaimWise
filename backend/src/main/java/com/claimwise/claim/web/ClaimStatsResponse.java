package com.claimwise.claim.web;

public record ClaimStatsResponse(
        long totalClaims,
        long openClaims,
        long actionRequiredClaims,
        long resolvedClaims,
        long assignedToMe,
        long unassignedClaims,
        long activePolicies
) {
}
