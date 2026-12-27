package com.claimwise.fraud.web;

import com.claimwise.fraud.domain.FraudRiskIndicator;
import com.claimwise.fraud.domain.RiskLevel;
import java.util.UUID;

public record FraudRiskIndicatorResponse(
        UUID id,
        String indicatorCode,
        String title,
        RiskLevel severity,
        int scoreContribution,
        String explanation,
        String evidenceReference
) {
    public static FraudRiskIndicatorResponse from(FraudRiskIndicator indicator) {
        return new FraudRiskIndicatorResponse(
                indicator.getId(),
                indicator.getIndicatorCode(),
                indicator.getTitle(),
                indicator.getSeverity(),
                indicator.getScoreContribution(),
                indicator.getExplanation(),
                indicator.getEvidenceReference()
        );
    }
}
