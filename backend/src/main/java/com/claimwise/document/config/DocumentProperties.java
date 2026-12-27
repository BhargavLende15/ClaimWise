package com.claimwise.document.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "claimwise.documents")
public record DocumentProperties(
        String storagePath,
        long maxFileSizeBytes,
        boolean tesseractEnabled,
        String tesseractCommand,
        int tesseractTimeoutSeconds,
        String tesseractLanguage
) {
}
