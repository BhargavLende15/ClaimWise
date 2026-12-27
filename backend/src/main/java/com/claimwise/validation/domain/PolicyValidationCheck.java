package com.claimwise.validation.domain;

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
@Table(name = "policy_validation_checks")
public class PolicyValidationCheck {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "validation_id", nullable = false)
    private PolicyValidationResult validation;

    @Column(name = "rule_code", nullable = false, length = 60)
    private String ruleCode;

    @Column(nullable = false, length = 120)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ValidationCheckStatus status;

    @Column(nullable = false, length = 600)
    private String message;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    protected PolicyValidationCheck() {
    }

    public PolicyValidationCheck(
            PolicyValidationResult validation,
            String ruleCode,
            String label,
            ValidationCheckStatus status,
            String message,
            int displayOrder
    ) {
        this.validation = validation;
        this.ruleCode = ruleCode;
        this.label = label;
        this.status = status;
        this.message = message;
        this.displayOrder = displayOrder;
    }

    public UUID getId() {
        return id;
    }

    public String getRuleCode() {
        return ruleCode;
    }

    public String getLabel() {
        return label;
    }

    public ValidationCheckStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }
}
