package com.claimwise.claim.web;

import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.identity.web.UserSummaryResponse;
import com.claimwise.policy.domain.PolicyType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ClaimSummaryResponse(
        UUID id,
        String claimNumber,
        UUID policyId,
        String policyNumber,
        PolicyType policyType,
        String title,
        ClaimStatus status,
        BigDecimal claimedAmount,
        LocalDate incidentDate,
        UserSummaryResponse customer,
        UserSummaryResponse assignedOfficer,
        UserSummaryResponse assignedInvestigator,
        Instant submittedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static ClaimSummaryResponse from(Claim claim) {
        return new ClaimSummaryResponse(
                claim.getId(),
                claim.getClaimNumber(),
                claim.getPolicy().getId(),
                claim.getPolicy().getPolicyNumber(),
                claim.getPolicy().getPolicyType(),
                claim.getTitle(),
                claim.getStatus(),
                claim.getClaimedAmount(),
                claim.getIncidentDate(),
                UserSummaryResponse.from(claim.getCustomer()),
                claim.getAssignedOfficer() == null ? null : UserSummaryResponse.from(claim.getAssignedOfficer()),
                claim.getAssignedInvestigator() == null ? null : UserSummaryResponse.from(claim.getAssignedInvestigator()),
                claim.getSubmittedAt(),
                claim.getCreatedAt(),
                claim.getUpdatedAt()
        );
    }
}
