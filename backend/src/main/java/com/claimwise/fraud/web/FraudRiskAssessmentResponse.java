package com.claimwise.fraud.web;

import com.claimwise.fraud.domain.FraudRiskAssessment;
import com.claimwise.fraud.domain.RiskLevel;
import com.claimwise.identity.web.UserSummaryResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FraudRiskAssessmentResponse(
        UUID id,
        UUID claimId,
        String claimNumber,
        int riskScore,
        RiskLevel riskLevel,
        String disclaimer,
        String summary,
        UserSummaryResponse evaluatedBy,
        Instant evaluatedAt,
        List<FraudRiskIndicatorResponse> indicators
) {
    public static FraudRiskAssessmentResponse from(FraudRiskAssessment assessment) {
        return new FraudRiskAssessmentResponse(
                assessment.getId(),
                assessment.getClaim().getId(),
                assessment.getClaim().getClaimNumber(),
                assessment.getRiskScore(),
                assessment.getRiskLevel(),
                assessment.getDisclaimer(),
                assessment.getSummary(),
                UserSummaryResponse.from(assessment.getEvaluatedBy()),
                assessment.getEvaluatedAt(),
                assessment.getIndicators().stream().map(FraudRiskIndicatorResponse::from).toList()
        );
    }
}
