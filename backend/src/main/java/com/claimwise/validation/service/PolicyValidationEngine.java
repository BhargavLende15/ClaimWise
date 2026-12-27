package com.claimwise.validation.service;

import com.claimwise.claim.domain.Claim;
import com.claimwise.document.domain.ClaimDocument;
import com.claimwise.policy.domain.Policy;
import com.claimwise.policy.domain.PolicyStatus;
import com.claimwise.validation.domain.ValidationCheckStatus;
import com.claimwise.validation.domain.ValidationOverallStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class PolicyValidationEngine {

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "from", "into", "that", "this", "not", "are", "was", "were",
            "have", "has", "without", "due", "other", "all", "any", "caused", "related", "under",
            "loss", "losses", "damage", "damages", "costs", "cost", "coverage", "claim", "policy",
            "events", "event", "items", "item", "normal", "general"
    );

    public EvaluationOutput evaluate(Claim claim, List<ClaimDocument> documents) {
        Policy policy = claim.getPolicy();
        List<RuleCheck> checks = new ArrayList<>();
        int order = 0;

        // 1. Policy ownership
        boolean ownsPolicy = policy.getCustomer().getId().equals(claim.getCustomer().getId());
        checks.add(new RuleCheck(
                "POLICY_OWNERSHIP",
                "Policy ownership",
                ownsPolicy ? ValidationCheckStatus.PASSED : ValidationCheckStatus.FAILED,
                ownsPolicy
                        ? "Claimant matches the registered policyholder on " + policy.getPolicyNumber() + "."
                        : "Claimant does not match the registered policyholder on " + policy.getPolicyNumber() + ".",
                order++
        ));

        // 2. Policy status
        boolean active = policy.getStatus() == PolicyStatus.ACTIVE;
        checks.add(new RuleCheck(
                "POLICY_STATUS",
                "Policy status",
                active ? ValidationCheckStatus.PASSED : ValidationCheckStatus.FAILED,
                active
                        ? "Policy is ACTIVE and eligible to accept claims."
                        : "Policy status is " + policy.getStatus() + ". Only ACTIVE policies are eligible.",
                order++
        ));

        // 3. Validity dates
        boolean withinDates = !claim.getIncidentDate().isBefore(policy.getEffectiveFrom())
                && !claim.getIncidentDate().isAfter(policy.getEffectiveUntil());
        checks.add(new RuleCheck(
                "POLICY_VALIDITY_DATES",
                "Policy validity window",
                withinDates ? ValidationCheckStatus.PASSED : ValidationCheckStatus.FAILED,
                withinDates
                        ? "Incident date " + claim.getIncidentDate() + " falls within " + policy.getEffectiveFrom()
                        + " to " + policy.getEffectiveUntil() + "."
                        : "Incident date " + claim.getIncidentDate() + " is outside policy validity ("
                        + policy.getEffectiveFrom() + " to " + policy.getEffectiveUntil() + ").",
                order++
        ));

        // Combined narrative text for deterministic keyword checks
        String combinedText = buildCombinedText(claim, documents);

        // 4. Coverage match (informational/warning — deterministic keyword scan)
        List<String> matchedCoverages = findMatchingPhrases(policy.getCoverages(), combinedText);
        if (!matchedCoverages.isEmpty()) {
            checks.add(new RuleCheck(
                    "COVERAGE_MATCH",
                    "Coverage alignment",
                    ValidationCheckStatus.PASSED,
                    "Claim narrative aligns with covered item(s): " + String.join("; ", matchedCoverages) + ".",
                    order++
            ));
        } else {
            checks.add(new RuleCheck(
                    "COVERAGE_MATCH",
                    "Coverage alignment",
                    ValidationCheckStatus.WARNING,
                    "No automatic keyword match found against listed coverages. Officer should verify coverage manually.",
                    order++
            ));
        }

        // 5. Exclusion screening (warning only — never auto-rejects)
        List<String> flaggedExclusions = findMatchingPhrases(policy.getExclusions(), combinedText);
        if (flaggedExclusions.isEmpty()) {
            checks.add(new RuleCheck(
                    "CLAIM_EXCLUSIONS",
                    "Exclusion screening",
                    ValidationCheckStatus.PASSED,
                    "No exclusion keywords were triggered by the claim description or extracted documents.",
                    order++
            ));
        } else {
            checks.add(new RuleCheck(
                    "CLAIM_EXCLUSIONS",
                    "Exclusion screening",
                    ValidationCheckStatus.WARNING,
                    "Potential overlap with policy exclusion(s): " + String.join("; ", flaggedExclusions)
                            + ". Manual officer verification required.",
                    order++
            ));
        }

        // 6. Deductible calculation
        BigDecimal claimed = money(claim.getClaimedAmount());
        BigDecimal deductible = money(policy.getDeductible());
        BigDecimal afterDeductible = claimed.subtract(deductible).max(BigDecimal.ZERO);
        boolean exceedsDeductible = claimed.compareTo(deductible) > 0;
        checks.add(new RuleCheck(
                "DEDUCTIBLE_APPLICATION",
                "Deductible applied",
                exceedsDeductible ? ValidationCheckStatus.PASSED : ValidationCheckStatus.WARNING,
                exceedsDeductible
                        ? "Deductible of $" + deductible + " subtracted from claimed $" + claimed
                        + ", leaving $" + afterDeductible + "."
                        : "Claimed amount ($" + claimed + ") does not exceed the policy deductible ($" + deductible
                        + "). Eligible payout before caps is $0.00.",
                order++
        ));

        // 7. Coverage & per-claim limits
        BigDecimal maxLimit = money(policy.getMaxClaimLimit());
        BigDecimal coverageCap = money(policy.getCoverageAmount());
        BigDecimal effectiveCap = maxLimit.min(coverageCap);
        boolean capped = afterDeductible.compareTo(effectiveCap) > 0;
        BigDecimal calculatedEligible = afterDeductible.min(effectiveCap);
        checks.add(new RuleCheck(
                "MAX_CLAIM_LIMIT",
                "Coverage and claim limits",
                capped ? ValidationCheckStatus.WARNING : ValidationCheckStatus.PASSED,
                capped
                        ? "Post-deductible amount ($" + afterDeductible + ") exceeds policy cap ($" + effectiveCap
                        + ") and has been capped at $" + calculatedEligible + "."
                        : "Post-deductible amount ($" + afterDeductible + ") is within policy max limit ($"
                        + effectiveCap + ").",
                order++
        ));

        // 8. Supporting documents
        boolean hasDocs = !documents.isEmpty();
        checks.add(new RuleCheck(
                "SUPPORTING_DOCUMENTS",
                "Supporting documentation",
                hasDocs ? ValidationCheckStatus.PASSED : ValidationCheckStatus.WARNING,
                hasDocs
                        ? documents.size() + " supporting document(s) attached to this claim."
                        : "No supporting documents attached yet. Evidence may be required before approval.",
                order
        ));

        boolean anyFailed = checks.stream().anyMatch(c -> c.status() == ValidationCheckStatus.FAILED);
        boolean anyWarning = checks.stream().anyMatch(c -> c.status() == ValidationCheckStatus.WARNING);

        ValidationOverallStatus overall;
        BigDecimal finalEligible;
        String summary;
        if (anyFailed) {
            overall = ValidationOverallStatus.INELIGIBLE;
            finalEligible = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            long failCount = checks.stream().filter(c -> c.status() == ValidationCheckStatus.FAILED).count();
            summary = failCount + " mandatory policy rule(s) failed. Claim is ineligible pending manual override review.";
        } else if (anyWarning) {
            overall = ValidationOverallStatus.REVIEW_REQUIRED;
            finalEligible = calculatedEligible;
            long warnCount = checks.stream().filter(c -> c.status() == ValidationCheckStatus.WARNING).count();
            summary = "Core policy checks passed with " + warnCount
                    + " warning(s). Estimated eligible payout: $" + finalEligible + ".";
        } else {
            overall = ValidationOverallStatus.ELIGIBLE;
            finalEligible = calculatedEligible;
            summary = "All deterministic policy checks passed. Estimated eligible payout: $" + finalEligible + ".";
        }

        return new EvaluationOutput(
                overall,
                claimed,
                deductible,
                maxLimit,
                coverageCap,
                finalEligible,
                summary,
                checks
        );
    }

    private String buildCombinedText(Claim claim, List<ClaimDocument> documents) {
        StringBuilder sb = new StringBuilder();
        sb.append(claim.getTitle()).append(' ').append(claim.getDescription()).append(' ');
        for (ClaimDocument doc : documents) {
            if (doc.getExtractedText() != null && !doc.getExtractedText().isBlank()) {
                sb.append(doc.getExtractedText()).append(' ');
            }
        }
        return sb.toString().toLowerCase(Locale.ROOT);
    }

    private List<String> findMatchingPhrases(List<String> items, String lowerText) {
        List<String> matches = new ArrayList<>();
        for (String item : items) {
            Set<String> keywords = Arrays.stream(item.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
                    .filter(token -> token.length() >= 4)
                    .filter(token -> !STOP_WORDS.contains(token))
                    .collect(Collectors.toSet());
            boolean matched = keywords.stream().anyMatch(lowerText::contains);
            if (matched) {
                matches.add(item);
            }
        }
        return matches;
    }

    private static BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    public record RuleCheck(
            String ruleCode,
            String label,
            ValidationCheckStatus status,
            String message,
            int displayOrder
    ) {
    }

    public record EvaluationOutput(
            ValidationOverallStatus overallStatus,
            BigDecimal claimedAmount,
            BigDecimal deductibleApplied,
            BigDecimal maxClaimLimit,
            BigDecimal coverageAmount,
            BigDecimal eligibleAmount,
            String summary,
            List<RuleCheck> checks
    ) {
    }
}
