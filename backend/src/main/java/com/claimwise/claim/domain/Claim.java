package com.claimwise.claim.domain;

import com.claimwise.identity.domain.User;
import com.claimwise.policy.domain.Policy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "claims")
public class Claim {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "claim_number", nullable = false, unique = true, length = 40)
    private String claimNumber;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "policy_id", nullable = false)
    private Policy policy;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_officer_id")
    private User assignedOfficer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_investigator_id")
    private User assignedInvestigator;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ClaimStatus status;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "incident_date", nullable = false)
    private LocalDate incidentDate;

    @Column(name = "incident_location", nullable = false, length = 200)
    private String incidentLocation;

    @Column(name = "claimed_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal claimedAmount;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Claim() {
    }

    public Claim(
            String claimNumber,
            Policy policy,
            User customer,
            ClaimStatus status,
            String title,
            String description,
            LocalDate incidentDate,
            String incidentLocation,
            BigDecimal claimedAmount
    ) {
        this.claimNumber = claimNumber;
        this.policy = policy;
        this.customer = customer;
        this.status = status;
        this.title = title;
        this.description = description;
        this.incidentDate = incidentDate;
        this.incidentLocation = incidentLocation;
        this.claimedAmount = claimedAmount;
        if (status == ClaimStatus.SUBMITTED) {
            this.submittedAt = Instant.now();
        }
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

    public void updateDraft(
            String title,
            String description,
            LocalDate incidentDate,
            String incidentLocation,
            BigDecimal claimedAmount
    ) {
        this.title = title;
        this.description = description;
        this.incidentDate = incidentDate;
        this.incidentLocation = incidentLocation;
        this.claimedAmount = claimedAmount;
    }

    public void transitionTo(ClaimStatus target) {
        if (!ClaimStatusTransitions.isAllowed(this.status, target)) {
            throw new IllegalStateException("Cannot transition claim from " + this.status + " to " + target);
        }
        this.status = target;
        if (target == ClaimStatus.SUBMITTED && this.submittedAt == null) {
            this.submittedAt = Instant.now();
        }
    }

    public void assignOfficer(User officer) {
        this.assignedOfficer = officer;
    }

    public void assignInvestigator(User investigator) {
        this.assignedInvestigator = investigator;
    }

    public UUID getId() {
        return id;
    }

    public String getClaimNumber() {
        return claimNumber;
    }

    public Policy getPolicy() {
        return policy;
    }

    public User getCustomer() {
        return customer;
    }

    public User getAssignedOfficer() {
        return assignedOfficer;
    }

    public User getAssignedInvestigator() {
        return assignedInvestigator;
    }

    public ClaimStatus getStatus() {
        return status;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getIncidentDate() {
        return incidentDate;
    }

    public String getIncidentLocation() {
        return incidentLocation;
    }

    public BigDecimal getClaimedAmount() {
        return claimedAmount;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
