package com.claimwise.ai.service;

import java.util.List;
import java.util.Map;

public interface AiModelProvider {

    String providerName();

    String chatModel();

    String embeddingModel();

    boolean isAvailable();

    ProviderResult generateInvestigationJson(String systemPrompt, String userPrompt);

    EmbeddingResult generateEmbedding(String text);

    record ProviderResult(boolean available, boolean success, String rawContent, String errorMessage) {
        public static ProviderResult ok(String rawContent) {
            return new ProviderResult(true, true, rawContent, null);
        }

        public static ProviderResult unavailable(String message) {
            return new ProviderResult(false, false, null, message);
        }

        public static ProviderResult failure(String message) {
            return new ProviderResult(true, false, null, message);
        }
    }

    record EmbeddingResult(boolean success, float[] vector, String errorMessage) {
        public static EmbeddingResult ok(float[] vector) {
            return new EmbeddingResult(true, vector, null);
        }

        public static EmbeddingResult failure(String message) {
            return new EmbeddingResult(false, null, message);
        }
    }

    record StructuredInvestigationOutput(
            String summary,
            Map<String, String> extractedInformation,
            List<String> inconsistencies,
            List<String> missingInformation,
            List<String> investigationSteps,
            List<String> evidenceReferences,
            List<String> uncertainties
    ) {
    }
}
