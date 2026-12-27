package com.claimwise.policy.web;

import com.claimwise.identity.web.UserSummaryResponse;
import com.claimwise.policy.domain.Policy;
import com.claimwise.policy.domain.PolicyStatus;
import com.claimwise.policy.domain.PolicyType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PolicySummaryResponse(
        UUID id,
        String policyNumber,
        PolicyType policyType,
        PolicyStatus status,
        String planName,
        BigDecimal coverageAmount,
        BigDecimal deductible,
        BigDecimal maxClaimLimit,
        LocalDate effectiveFrom,
        LocalDate effectiveUntil,
        UserSummaryResponse customer
) {
    public static PolicySummaryResponse from(Policy policy) {
        return new PolicySummaryResponse(
                policy.getId(),
                policy.getPolicyNumber(),
                policy.getPolicyType(),
                policy.getStatus(),
                policy.getPlanName(),
                policy.getCoverageAmount(),
                policy.getDeductible(),
                policy.getMaxClaimLimit(),
                policy.getEffectiveFrom(),
                policy.getEffectiveUntil(),
                UserSummaryResponse.from(policy.getCustomer())
        );
    }
}
