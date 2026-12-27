package com.claimwise.validation.domain;

import com.claimwise.claim.domain.Claim;
import com.claimwise.identity.domain.User;
import com.claimwise.policy.domain.Policy;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "policy_validation_results")
public class PolicyValidationResult {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "policy_id", nullable = false)
    private Policy policy;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "evaluated_by_id", nullable = false)
    private User evaluatedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "overall_status", nullable = false, length = 25)
    private ValidationOverallStatus overallStatus;

    @Column(name = "claimed_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal claimedAmount;

    @Column(name = "deductible_applied", nullable = false, precision = 14, scale = 2)
    private BigDecimal deductibleApplied;

    @Column(name = "max_claim_limit", nullable = false, precision = 14, scale = 2)
    private BigDecimal maxClaimLimit;

    @Column(name = "coverage_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal coverageAmount;

    @Column(name = "eligible_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal eligibleAmount;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(name = "evaluated_at", nullable = false)
    private Instant evaluatedAt;

    @OneToMany(mappedBy = "validation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("displayOrder ASC")
    private List<PolicyValidationCheck> checks = new ArrayList<>();

    protected PolicyValidationResult() {
    }

    public PolicyValidationResult(
            Claim claim,
            Policy policy,
            User evaluatedBy,
            ValidationOverallStatus overallStatus,
            BigDecimal claimedAmount,
            BigDecimal deductibleApplied,
            BigDecimal maxClaimLimit,
            BigDecimal coverageAmount,
            BigDecimal eligibleAmount,
            String summary
    ) {
        this.claim = claim;
        this.policy = policy;
        this.evaluatedBy = evaluatedBy;
        this.overallStatus = overallStatus;
        this.claimedAmount = claimedAmount;
        this.deductibleApplied = deductibleApplied;
        this.maxClaimLimit = maxClaimLimit;
        this.coverageAmount = coverageAmount;
        this.eligibleAmount = eligibleAmount;
        this.summary = summary;
    }

    @PrePersist
    void onCreate() {
        if (evaluatedAt == null) {
            evaluatedAt = Instant.now();
        }
    }

    public void addCheck(String ruleCode, String label, ValidationCheckStatus status, String message, int order) {
        checks.add(new PolicyValidationCheck(this, ruleCode, label, status, message, order));
    }

    public UUID getId() {
        return id;
    }

    public Claim getClaim() {
        return claim;
    }

    public Policy getPolicy() {
        return policy;
    }

    public User getEvaluatedBy() {
        return evaluatedBy;
    }

    public ValidationOverallStatus getOverallStatus() {
        return overallStatus;
    }

    public BigDecimal getClaimedAmount() {
        return claimedAmount;
    }

    public BigDecimal getDeductibleApplied() {
        return deductibleApplied;
    }

    public BigDecimal getMaxClaimLimit() {
        return maxClaimLimit;
    }

    public BigDecimal getCoverageAmount() {
        return coverageAmount;
    }

    public BigDecimal getEligibleAmount() {
        return eligibleAmount;
    }

    public String getSummary() {
        return summary;
    }

    public Instant getEvaluatedAt() {
        return evaluatedAt;
    }

    public List<PolicyValidationCheck> getChecks() {
        return checks;
    }
}
