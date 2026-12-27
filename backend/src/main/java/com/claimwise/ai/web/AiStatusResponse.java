package com.claimwise.ai.web;

public record AiStatusResponse(
        boolean enabled,
        boolean available,
        String provider,
        String chatModel,
        String embeddingModel,
        String baseUrl,
        String message
) {
}
