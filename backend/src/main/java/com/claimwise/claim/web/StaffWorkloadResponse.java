package com.claimwise.claim.web;

import com.claimwise.identity.domain.RoleName;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record StaffWorkloadResponse(
        long unassignedClaims,
        List<MemberWorkload> officers,
        List<MemberWorkload> investigators
) {
    public record MemberWorkload(
            UUID userId,
            String name,
            String email,
            RoleName role,
            long activeCount,
            long totalAssignedCount
    ) {
    }

    public record DecisionRequest(
            @jakarta.validation.constraints.NotBlank(message = "Decision reason is required.")
            @jakarta.validation.constraints.Size(max = 1000, message = "Reason must be at most 1000 characters.")
            String reason,
            @jakarta.validation.constraints.DecimalMin(value = "0.00", message = "Approved amount cannot be negative.")
            BigDecimal approvedAmount
    ) {
    }

    public record EscalateRequest(
            @jakarta.validation.constraints.NotBlank(message = "Escalation reason is required.")
            @jakarta.validation.constraints.Size(max = 1000, message = "Reason must be at most 1000 characters.")
            String reason,
            UUID investigatorId
    ) {
    }
}
