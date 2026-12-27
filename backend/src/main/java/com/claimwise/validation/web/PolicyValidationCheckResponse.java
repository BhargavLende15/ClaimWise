package com.claimwise.validation.web;

import com.claimwise.validation.domain.PolicyValidationCheck;
import com.claimwise.validation.domain.ValidationCheckStatus;
import java.util.UUID;

public record PolicyValidationCheckResponse(
        UUID id,
        String ruleCode,
        String label,
        ValidationCheckStatus status,
        String message
) {
    public static PolicyValidationCheckResponse from(PolicyValidationCheck check) {
        return new PolicyValidationCheckResponse(
                check.getId(),
                check.getRuleCode(),
                check.getLabel(),
                check.getStatus(),
                check.getMessage()
        );
    }
}
