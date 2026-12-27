package com.claimwise.claim.web;

import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.claim.domain.ClaimStatusTransitions;
import com.claimwise.identity.web.UserSummaryResponse;
import com.claimwise.policy.web.PolicyResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ClaimDetailResponse(
        UUID id,
        String claimNumber,
        ClaimStatus status,
        String title,
        String description,
        LocalDate incidentDate,
        String incidentLocation,
        BigDecimal claimedAmount,
        PolicyResponse policy,
        UserSummaryResponse customer,
        UserSummaryResponse assignedOfficer,
        UserSummaryResponse assignedInvestigator,
        List<ClaimStatus> allowedNextStatuses,
        Instant submittedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static ClaimDetailResponse from(Claim claim) {
        return new ClaimDetailResponse(
                claim.getId(),
                claim.getClaimNumber(),
                claim.getStatus(),
                claim.getTitle(),
                claim.getDescription(),
                claim.getIncidentDate(),
                claim.getIncidentLocation(),
                claim.getClaimedAmount(),
                PolicyResponse.from(claim.getPolicy()),
                UserSummaryResponse.from(claim.getCustomer()),
                claim.getAssignedOfficer() == null ? null : UserSummaryResponse.from(claim.getAssignedOfficer()),
                claim.getAssignedInvestigator() == null ? null : UserSummaryResponse.from(claim.getAssignedInvestigator()),
                ClaimStatusTransitions.allowedFrom(claim.getStatus()),
                claim.getSubmittedAt(),
                claim.getCreatedAt(),
                claim.getUpdatedAt()
        );
    }
}
