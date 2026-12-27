package com.claimwise.analytics.web;

import com.claimwise.analytics.web.AnalyticsOverviewResponse.PolicyTypeMetric;
import com.claimwise.analytics.web.AnalyticsOverviewResponse.StatusCount;
import java.math.BigDecimal;
import java.util.List;

public record CustomerAnalyticsResponse(
        long totalClaims,
        long openClaims,
        long resolvedClaims,
        BigDecimal totalClaimedAmount,
        List<StatusCount> statusDistribution,
        List<PolicyTypeMetric> policyTypeDistribution
) {
}
