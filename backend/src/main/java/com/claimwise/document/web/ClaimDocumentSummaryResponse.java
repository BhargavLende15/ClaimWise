package com.claimwise.document.web;

import com.claimwise.document.domain.ClaimDocument;
import com.claimwise.document.domain.DocumentProcessingStatus;
import com.claimwise.document.domain.DocumentType;
import com.claimwise.document.domain.ExtractionMethod;
import com.claimwise.identity.web.UserSummaryResponse;
import java.time.Instant;
import java.util.UUID;

public record ClaimDocumentSummaryResponse(
        UUID id,
        UUID claimId,
        DocumentType documentType,
        String originalFilename,
        String contentType,
        long sizeBytes,
        String sha256Hash,
        DocumentProcessingStatus processingStatus,
        ExtractionMethod extractionMethod,
        Integer pageCount,
        boolean hasExtractedText,
        String processingError,
        UserSummaryResponse uploadedBy,
        Instant processedAt,
        Instant createdAt
) {
    public static ClaimDocumentSummaryResponse from(ClaimDocument doc) {
        return new ClaimDocumentSummaryResponse(
                doc.getId(),
                doc.getClaim().getId(),
                doc.getDocumentType(),
                doc.getOriginalFilename(),
                doc.getContentType(),
                doc.getSizeBytes(),
                doc.getSha256Hash(),
                doc.getProcessingStatus(),
                doc.getExtractionMethod(),
                doc.getPageCount(),
                doc.getExtractedText() != null && !doc.getExtractedText().isBlank(),
                doc.getProcessingError(),
                UserSummaryResponse.from(doc.getUploadedBy()),
                doc.getProcessedAt(),
                doc.getCreatedAt()
        );
    }
}
