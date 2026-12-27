package com.claimwise.document.domain;

import com.claimwise.claim.domain.Claim;
import com.claimwise.identity.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "claim_documents")
public class ClaimDocument {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by_id", nullable = false)
    private User uploadedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 40)
    private DocumentType documentType;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "storage_key", nullable = false, unique = true, length = 255)
    private String storageKey;

    @Column(name = "content_type", nullable = false, length = 80)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "sha256_hash", nullable = false, length = 64)
    private String sha256Hash;

    @Enumerated(EnumType.STRING)
    @Column(name = "processing_status", nullable = false, length = 30)
    private DocumentProcessingStatus processingStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "extraction_method", nullable = false, length = 30)
    private ExtractionMethod extractionMethod;

    @Column(name = "extracted_text", columnDefinition = "TEXT")
    private String extractedText;

    @Column(name = "processing_error", length = 1000)
    private String processingError;

    @Column(name = "page_count")
    private Integer pageCount;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ClaimDocument() {
    }

    public ClaimDocument(
            Claim claim,
            User uploadedBy,
            DocumentType documentType,
            String originalFilename,
            String storageKey,
            String contentType,
            long sizeBytes,
            String sha256Hash
    ) {
        this.claim = claim;
        this.uploadedBy = uploadedBy;
        this.documentType = documentType;
        this.originalFilename = originalFilename;
        this.storageKey = storageKey;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.sha256Hash = sha256Hash;
        this.processingStatus = DocumentProcessingStatus.PENDING;
        this.extractionMethod = ExtractionMethod.NONE;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void markProcessing() {
        this.processingStatus = DocumentProcessingStatus.PROCESSING;
        this.processingError = null;
    }

    public void markCompleted(ExtractionMethod method, String text, Integer pageCount) {
        this.processingStatus = DocumentProcessingStatus.COMPLETED;
        this.extractionMethod = method;
        this.extractedText = text;
        this.pageCount = pageCount;
        this.processingError = null;
        this.processedAt = Instant.now();
    }

    public void markFailed(ExtractionMethod method, String errorMessage, Integer pageCount) {
        this.processingStatus = DocumentProcessingStatus.FAILED;
        this.extractionMethod = method;
        this.processingError = truncate(errorMessage, 1000);
        this.pageCount = pageCount;
        this.processedAt = Instant.now();
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    public UUID getId() {
        return id;
    }

    public Claim getClaim() {
        return claim;
    }

    public User getUploadedBy() {
        return uploadedBy;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256Hash() {
        return sha256Hash;
    }

    public DocumentProcessingStatus getProcessingStatus() {
        return processingStatus;
    }

    public ExtractionMethod getExtractionMethod() {
        return extractionMethod;
    }

    public String getExtractedText() {
        return extractedText;
    }

    public String getProcessingError() {
        return processingError;
    }

    public Integer getPageCount() {
        return pageCount;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
