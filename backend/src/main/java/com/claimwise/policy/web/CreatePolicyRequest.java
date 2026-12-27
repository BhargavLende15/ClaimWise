package com.claimwise.policy.web;

import com.claimwise.policy.domain.PolicyType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreatePolicyRequest(
        @NotNull(message = "Customer is required.")
        UUID customerId,
        @NotNull(message = "Policy type is required.")
        PolicyType policyType,
        @NotBlank(message = "Plan name is required.")
        @Size(max = 120, message = "Plan name must be at most 120 characters.")
        String planName,
        @NotBlank(message = "Description is required.")
        @Size(max = 2000, message = "Description must be at most 2000 characters.")
        String description,
        @NotNull(message = "Coverage amount is required.")
        @DecimalMin(value = "0.01", message = "Coverage amount must be greater than zero.")
        BigDecimal coverageAmount,
        @NotNull(message = "Deductible is required.")
        @DecimalMin(value = "0.00", message = "Deductible cannot be negative.")
        BigDecimal deductible,
        @NotNull(message = "Maximum claim limit is required.")
        @DecimalMin(value = "0.01", message = "Maximum claim limit must be greater than zero.")
        BigDecimal maxClaimLimit,
        @NotNull(message = "Effective start date is required.")
        LocalDate effectiveFrom,
        @NotNull(message = "Effective end date is required.")
        LocalDate effectiveUntil,
        @NotEmpty(message = "At least one coverage item is required.")
        List<@NotBlank(message = "Coverage item cannot be blank.") @Size(max = 240) String> coverages,
        List<@NotBlank(message = "Exclusion item cannot be blank.") @Size(max = 240) String> exclusions
) {
}
