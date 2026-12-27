package com.claimwise.fraud.domain;

import com.claimwise.claim.domain.Claim;
import com.claimwise.identity.domain.User;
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
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "fraud_risk_assessments")
public class FraudRiskAssessment {

    public static final String DISCLAIMER =
            "Fraud risk indicators are automated investigation signals only and do not constitute proof of fraud. Human review is required.";

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "evaluated_by_id", nullable = false)
    private User evaluatedBy;

    @Column(name = "risk_score", nullable = false)
    private int riskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", nullable = false, length = 20)
    private RiskLevel riskLevel;

    @Column(nullable = false, length = 300)
    private String disclaimer;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(name = "evaluated_at", nullable = false)
    private Instant evaluatedAt;

    @OneToMany(mappedBy = "assessment", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("displayOrder ASC")
    private List<FraudRiskIndicator> indicators = new ArrayList<>();

    protected FraudRiskAssessment() {
    }

    public FraudRiskAssessment(Claim claim, User evaluatedBy, int riskScore, RiskLevel riskLevel, String summary) {
        this.claim = claim;
        this.evaluatedBy = evaluatedBy;
        this.riskScore = riskScore;
        this.riskLevel = riskLevel;
        this.disclaimer = DISCLAIMER;
        this.summary = summary;
    }

    @PrePersist
    void onCreate() {
        if (evaluatedAt == null) {
            evaluatedAt = Instant.now();
        }
    }

    public void addIndicator(
            String code,
            String title,
            RiskLevel severity,
            int scoreContribution,
            String explanation,
            String evidenceReference,
            int displayOrder
    ) {
        indicators.add(new FraudRiskIndicator(
                this,
                code,
                title,
                severity,
                scoreContribution,
                explanation,
                evidenceReference,
                displayOrder
        ));
    }

    public UUID getId() {
        return id;
    }

    public Claim getClaim() {
        return claim;
    }

    public User getEvaluatedBy() {
        return evaluatedBy;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public String getSummary() {
        return summary;
    }

    public Instant getEvaluatedAt() {
        return evaluatedAt;
    }

    public List<FraudRiskIndicator> getIndicators() {
        return indicators;
    }
}
