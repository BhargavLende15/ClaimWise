package com.claimwise.policy.web;

import com.claimwise.policy.domain.PolicyStatus;
import jakarta.validation.constraints.NotNull;

public record UpdatePolicyStatusRequest(
        @NotNull(message = "Status is required.")
        PolicyStatus status
) {
}
