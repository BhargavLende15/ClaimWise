package com.claimwise.claim.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateClaimRequest(
        @NotNull(message = "Policy is required.")
        UUID policyId,
        @NotBlank(message = "Title is required.")
        @Size(max = 160, message = "Title must be at most 160 characters.")
        String title,
        @NotBlank(message = "Description is required.")
        @Size(max = 2000, message = "Description must be at most 2000 characters.")
        String description,
        @NotNull(message = "Incident date is required.")
        @PastOrPresent(message = "Incident date cannot be in the future.")
        LocalDate incidentDate,
        @NotBlank(message = "Incident location is required.")
        @Size(max = 200, message = "Incident location must be at most 200 characters.")
        String incidentLocation,
        @NotNull(message = "Claimed amount is required.")
        @DecimalMin(value = "0.01", message = "Claimed amount must be greater than zero.")
        BigDecimal claimedAmount,
        boolean submitImmediately
) {
}
