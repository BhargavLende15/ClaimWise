package com.claimwise.fraud.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "fraud_risk_indicators")
public class FraudRiskIndicator {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "assessment_id", nullable = false)
    private FraudRiskAssessment assessment;

    @Column(name = "indicator_code", nullable = false, length = 60)
    private String indicatorCode;

    @Column(nullable = false, length = 140)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RiskLevel severity;

    @Column(name = "score_contribution", nullable = false)
    private int scoreContribution;

    @Column(nullable = false, length = 800)
    private String explanation;

    @Column(name = "evidence_reference", length = 500)
    private String evidenceReference;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    protected FraudRiskIndicator() {
    }

    public FraudRiskIndicator(
            FraudRiskAssessment assessment,
            String indicatorCode,
            String title,
            RiskLevel severity,
            int scoreContribution,
            String explanation,
            String evidenceReference,
            int displayOrder
    ) {
        this.assessment = assessment;
        this.indicatorCode = indicatorCode;
        this.title = title;
        this.severity = severity;
        this.scoreContribution = scoreContribution;
        this.explanation = explanation;
        this.evidenceReference = evidenceReference;
        this.displayOrder = displayOrder;
    }

    public UUID getId() {
        return id;
    }

    public String getIndicatorCode() {
        return indicatorCode;
    }

    public String getTitle() {
        return title;
    }

    public RiskLevel getSeverity() {
        return severity;
    }

    public int getScoreContribution() {
        return scoreContribution;
    }

    public String getExplanation() {
        return explanation;
    }

    public String getEvidenceReference() {
        return evidenceReference;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }
}
