package com.claimwise.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.identity.domain.Role;
import com.claimwise.identity.domain.RoleName;
import com.claimwise.identity.domain.User;
import com.claimwise.policy.domain.Policy;
import com.claimwise.policy.domain.PolicyStatus;
import com.claimwise.policy.domain.PolicyType;
import com.claimwise.validation.domain.ValidationCheckStatus;
import com.claimwise.validation.domain.ValidationOverallStatus;
import com.claimwise.validation.service.PolicyValidationEngine;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PolicyValidationEngineTest {

    private final PolicyValidationEngine engine = new PolicyValidationEngine();

    @Test
    void computesDeductibleAndCapsAtMaxClaimLimit() throws Exception {
        User customer = userWithId(UUID.randomUUID(), "alice@test.com");
        Policy policy = new Policy(
                "POL-AUTO-1",
                customer,
                PolicyType.AUTO,
                PolicyStatus.ACTIVE,
                "Auto Shield",
                "Auto coverage",
                new BigDecimal("50000.00"),
                new BigDecimal("500.00"),
                new BigDecimal("5000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                List.of("Collision damage"),
                List.of("Racing activities")
        );
        Claim claim = new Claim(
                "CLM-1",
                policy,
                customer,
                ClaimStatus.UNDER_REVIEW,
                "Highway collision",
                "Collision damage on front bumper.",
                LocalDate.of(2026, 6, 15),
                "Highway 1",
                new BigDecimal("8000.00")
        );

        PolicyValidationEngine.EvaluationOutput result = engine.evaluate(claim, List.of());

        assertEquals(ValidationOverallStatus.REVIEW_REQUIRED, result.overallStatus());
        assertEquals(new BigDecimal("500.00"), result.deductibleApplied());
        assertEquals(new BigDecimal("5000.00"), result.eligibleAmount());
        assertTrue(result.checks().stream()
                .anyMatch(c -> c.ruleCode().equals("MAX_CLAIM_LIMIT") && c.status() == ValidationCheckStatus.WARNING));
    }

    @Test
    void marksExpiredPolicyIneligibleWithZeroEligibleAmount() throws Exception {
        User customer = userWithId(UUID.randomUUID(), "bob@test.com");
        Policy policy = new Policy(
                "POL-TRVL-1",
                customer,
                PolicyType.TRAVEL,
                PolicyStatus.EXPIRED,
                "Travel Assist",
                "Travel coverage",
                new BigDecimal("20000.00"),
                new BigDecimal("200.00"),
                new BigDecimal("10000.00"),
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 12, 31),
                List.of("Medical evacuation"),
                List.of("Change of mind")
        );
        Claim claim = new Claim(
                "CLM-2",
                policy,
                customer,
                ClaimStatus.SUBMITTED,
                "Trip cancellation",
                "Cancelled trip due to change of mind.",
                LocalDate.of(2026, 2, 10),
                "Airport",
                new BigDecimal("1500.00")
        );

        PolicyValidationEngine.EvaluationOutput result = engine.evaluate(claim, List.of());

        assertEquals(ValidationOverallStatus.INELIGIBLE, result.overallStatus());
        assertEquals(new BigDecimal("0.00"), result.eligibleAmount());
        assertTrue(result.checks().stream()
                .anyMatch(c -> c.ruleCode().equals("POLICY_STATUS") && c.status() == ValidationCheckStatus.FAILED));
        assertTrue(result.checks().stream()
                .anyMatch(c -> c.ruleCode().equals("POLICY_VALIDITY_DATES") && c.status() == ValidationCheckStatus.FAILED));
        assertTrue(result.checks().stream()
                .anyMatch(c -> c.ruleCode().equals("CLAIM_EXCLUSIONS") && c.status() == ValidationCheckStatus.WARNING));
    }

    private User userWithId(UUID id, String email) throws Exception {
        Role role = new Role(RoleName.CUSTOMER, "Customer");
        User user = new User(email, "hash", "Test", "User", role);
        Field idField = User.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(user, id);
        return user;
    }
}
