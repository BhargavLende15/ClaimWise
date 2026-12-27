package com.claimwise.claim.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record AssignInvestigatorRequest(
        @NotNull(message = "Investigator is required.")
        UUID investigatorId,
        @Size(max = 1000, message = "Note must be at most 1000 characters.")
        String note
) {
}
