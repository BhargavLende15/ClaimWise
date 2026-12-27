package com.claimwise.fraud.web;

import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.fraud.domain.RiskLevel;
import com.claimwise.policy.domain.PolicyType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FraudDashboardResponse(
        long totalAssessedClaims,
        long highRiskCount,
        long mediumRiskCount,
        long lowRiskCount,
        String disclaimer,
        List<FlaggedClaimItem> assessedClaims
) {
    public record FlaggedClaimItem(
            UUID assessmentId,
            UUID claimId,
            String claimNumber,
            String title,
            ClaimStatus claimStatus,
            PolicyType policyType,
            BigDecimal claimedAmount,
            String customerName,
            int riskScore,
            RiskLevel riskLevel,
            int indicatorCount,
            String summary,
            Instant evaluatedAt
    ) {
    }
}
