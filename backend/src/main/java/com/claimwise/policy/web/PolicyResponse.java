package com.claimwise.policy.web;

import com.claimwise.identity.web.UserSummaryResponse;
import com.claimwise.policy.domain.Policy;
import com.claimwise.policy.domain.PolicyStatus;
import com.claimwise.policy.domain.PolicyType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PolicyResponse(
        UUID id,
        String policyNumber,
        PolicyType policyType,
        PolicyStatus status,
        String planName,
        String description,
        BigDecimal coverageAmount,
        BigDecimal deductible,
        BigDecimal maxClaimLimit,
        LocalDate effectiveFrom,
        LocalDate effectiveUntil,
        List<String> coverages,
        List<String> exclusions,
        UserSummaryResponse customer,
        Instant createdAt,
        Instant updatedAt
) {
    public static PolicyResponse from(Policy policy) {
        return new PolicyResponse(
                policy.getId(),
                policy.getPolicyNumber(),
                policy.getPolicyType(),
                policy.getStatus(),
                policy.getPlanName(),
                policy.getDescription(),
                policy.getCoverageAmount(),
                policy.getDeductible(),
                policy.getMaxClaimLimit(),
                policy.getEffectiveFrom(),
                policy.getEffectiveUntil(),
                List.copyOf(policy.getCoverages()),
                List.copyOf(policy.getExclusions()),
                UserSummaryResponse.from(policy.getCustomer()),
                policy.getCreatedAt(),
                policy.getUpdatedAt()
        );
    }
}
