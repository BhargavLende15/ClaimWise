package com.claimwise.ai.web;

import com.claimwise.ai.domain.AiReportStatus;
import com.claimwise.identity.web.UserSummaryResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AiInvestigationReportResponse(
        UUID id,
        UUID claimId,
        String claimNumber,
        AiReportStatus status,
        String provider,
        String modelName,
        String embeddingModel,
        boolean usedRag,
        String summary,
        Map<String, String> extractedInformation,
        List<String> inconsistencies,
        List<String> missingInformation,
        List<String> investigationSteps,
        List<String> evidenceReferences,
        List<SimilarClaimItem> similarClaims,
        List<String> uncertainties,
        String disclaimer,
        String errorMessage,
        UserSummaryResponse requestedBy,
        Instant generatedAt
) {
    public record SimilarClaimItem(
            UUID claimId,
            String claimNumber,
            String title,
            String policyType,
            String status,
            BigDecimal claimedAmount,
            double similarityScore,
            String similarityMethod
    ) {
    }
}
