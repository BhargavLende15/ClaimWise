package com.claimwise.validation.web;

import com.claimwise.identity.web.UserSummaryResponse;
import com.claimwise.validation.domain.PolicyValidationResult;
import com.claimwise.validation.domain.ValidationOverallStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PolicyValidationResponse(
        UUID id,
        UUID claimId,
        UUID policyId,
        String policyNumber,
        ValidationOverallStatus overallStatus,
        BigDecimal claimedAmount,
        BigDecimal deductibleApplied,
        BigDecimal maxClaimLimit,
        BigDecimal coverageAmount,
        BigDecimal eligibleAmount,
        String summary,
        UserSummaryResponse evaluatedBy,
        Instant evaluatedAt,
        List<PolicyValidationCheckResponse> checks
) {
    public static PolicyValidationResponse from(PolicyValidationResult result) {
        return new PolicyValidationResponse(
                result.getId(),
                result.getClaim().getId(),
                result.getPolicy().getId(),
                result.getPolicy().getPolicyNumber(),
                result.getOverallStatus(),
                result.getClaimedAmount(),
                result.getDeductibleApplied(),
                result.getMaxClaimLimit(),
                result.getCoverageAmount(),
                result.getEligibleAmount(),
                result.getSummary(),
                UserSummaryResponse.from(result.getEvaluatedBy()),
                result.getEvaluatedAt(),
                result.getChecks().stream().map(PolicyValidationCheckResponse::from).toList()
        );
    }
}
