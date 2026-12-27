package com.claimwise.analytics.web;

import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.fraud.domain.RiskLevel;
import com.claimwise.policy.domain.PolicyType;
import java.math.BigDecimal;
import java.util.List;

public record AnalyticsOverviewResponse(
        long totalClaims,
        long openClaims,
        long approvedOrSettledClaims,
        long rejectedClaims,
        long unassignedClaims,
        BigDecimal totalClaimedAmount,
        BigDecimal totalPotentialPayout,
        Double averageProcessingHours,
        List<StatusCount> statusDistribution,
        List<PolicyTypeMetric> policyTypeDistribution,
        List<MonthlyTrend> monthlyTrends,
        List<RiskCount> fraudRiskDistribution,
        List<WorkloadMetric> officerWorkload
) {
    public record StatusCount(ClaimStatus status, long count) {
    }

    public record PolicyTypeMetric(PolicyType policyType, long count, BigDecimal claimedAmount) {
    }

    public record MonthlyTrend(String month, long count, BigDecimal claimedAmount) {
    }

    public record RiskCount(RiskLevel riskLevel, long count) {
    }

    public record WorkloadMetric(String name, long activeCount, long totalCount) {
    }
}
