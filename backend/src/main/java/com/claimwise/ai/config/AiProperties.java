package com.claimwise.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "claimwise.ai")
public record AiProperties(
        boolean enabled,
        String provider,
        String ollamaBaseUrl,
        String chatModel,
        String embeddingModel,
        int embeddingDimensions,
        int timeoutSeconds,
        int ragTopK
) {
}
