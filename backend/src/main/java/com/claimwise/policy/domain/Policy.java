package com.claimwise.policy.domain;

import com.claimwise.identity.domain.User;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "policies")
public class Policy {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "policy_number", nullable = false, unique = true, length = 40)
    private String policyNumber;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @Enumerated(EnumType.STRING)
    @Column(name = "policy_type", nullable = false, length = 30)
    private PolicyType policyType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PolicyStatus status;

    @Column(name = "plan_name", nullable = false, length = 120)
    private String planName;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "coverage_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal coverageAmount;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal deductible;

    @Column(name = "max_claim_limit", nullable = false, precision = 14, scale = 2)
    private BigDecimal maxClaimLimit;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_until", nullable = false)
    private LocalDate effectiveUntil;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "policy_coverages", joinColumns = @JoinColumn(name = "policy_id"))
    @OrderColumn(name = "display_order")
    @Column(name = "coverage_item", nullable = false, length = 240)
    private List<String> coverages = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "policy_exclusions", joinColumns = @JoinColumn(name = "policy_id"))
    @OrderColumn(name = "display_order")
    @Column(name = "exclusion_item", nullable = false, length = 240)
    private List<String> exclusions = new ArrayList<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Policy() {
    }

    public Policy(
            String policyNumber,
            User customer,
            PolicyType policyType,
            PolicyStatus status,
            String planName,
            String description,
            BigDecimal coverageAmount,
            BigDecimal deductible,
            BigDecimal maxClaimLimit,
            LocalDate effectiveFrom,
            LocalDate effectiveUntil,
            List<String> coverages,
            List<String> exclusions
    ) {
        this.policyNumber = policyNumber;
        this.customer = customer;
        this.policyType = policyType;
        this.status = status;
        this.planName = planName;
        this.description = description;
        this.coverageAmount = coverageAmount;
        this.deductible = deductible;
        this.maxClaimLimit = maxClaimLimit;
        this.effectiveFrom = effectiveFrom;
        this.effectiveUntil = effectiveUntil;
        this.coverages = new ArrayList<>(coverages);
        this.exclusions = new ArrayList<>(exclusions);
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void updateStatus(PolicyStatus newStatus) {
        this.status = newStatus;
    }

    public boolean isValidOn(LocalDate date) {
        return status == PolicyStatus.ACTIVE
                && !date.isBefore(effectiveFrom)
                && !date.isAfter(effectiveUntil);
    }

    public UUID getId() {
        return id;
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public User getCustomer() {
        return customer;
    }

    public PolicyType getPolicyType() {
        return policyType;
    }

    public PolicyStatus getStatus() {
        return status;
    }

    public String getPlanName() {
        return planName;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getCoverageAmount() {
        return coverageAmount;
    }

    public BigDecimal getDeductible() {
        return deductible;
    }

    public BigDecimal getMaxClaimLimit() {
        return maxClaimLimit;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public LocalDate getEffectiveUntil() {
        return effectiveUntil;
    }

    public List<String> getCoverages() {
        return coverages;
    }

    public List<String> getExclusions() {
        return exclusions;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
