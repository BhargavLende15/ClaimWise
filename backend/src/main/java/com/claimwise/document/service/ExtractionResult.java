package com.claimwise.document.service;

import com.claimwise.document.domain.ExtractionMethod;

public record ExtractionResult(
        boolean success,
        ExtractionMethod method,
        String text,
        Integer pageCount,
        String errorMessage
) {
    public static ExtractionResult completed(ExtractionMethod method, String text, Integer pageCount) {
        return new ExtractionResult(true, method, text, pageCount, null);
    }

    public static ExtractionResult failed(ExtractionMethod method, String errorMessage, Integer pageCount) {
        return new ExtractionResult(false, method, null, pageCount, errorMessage);
    }
}
