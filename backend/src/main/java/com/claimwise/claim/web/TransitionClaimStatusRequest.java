package com.claimwise.claim.web;

import com.claimwise.claim.domain.ClaimStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TransitionClaimStatusRequest(
        @NotNull(message = "Target status is required.")
        ClaimStatus targetStatus,
        @Size(max = 1000, message = "Note must be at most 1000 characters.")
        String note
) {
}
