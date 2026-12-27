package com.claimwise.claim.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record AssignClaimRequest(
        @NotNull(message = "Officer is required.")
        UUID officerId,
        @Size(max = 1000, message = "Note must be at most 1000 characters.")
        String note
) {
}
