package com.claimwise.ai.domain;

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
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "ai_investigation_reports")
public class AiInvestigationReport {

    public static final String DISCLAIMER =
            "AI-generated investigation observations are advisory only. They do not determine policy eligibility or approve/reject claims. Human review and verification of source evidence are mandatory.";

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by_id", nullable = false)
    private User requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AiReportStatus status;

    @Column(nullable = false, length = 40)
    private String provider;

    @Column(name = "model_name", nullable = false, length = 80)
    private String modelName;

    @Column(name = "embedding_model", length = 80)
    private String embeddingModel;

    @Column(name = "used_rag", nullable = false)
    private boolean usedRag;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(name = "extracted_information_json", columnDefinition = "TEXT")
    private String extractedInformationJson;

    @Column(name = "inconsistencies_json", columnDefinition = "TEXT")
    private String inconsistenciesJson;

    @Column(name = "missing_information_json", columnDefinition = "TEXT")
    private String missingInformationJson;

    @Column(name = "investigation_steps_json", columnDefinition = "TEXT")
    private String investigationStepsJson;

    @Column(name = "evidence_references_json", columnDefinition = "TEXT")
    private String evidenceReferencesJson;

    @Column(name = "similar_claims_json", columnDefinition = "TEXT")
    private String similarClaimsJson;

    @Column(name = "uncertainties_json", columnDefinition = "TEXT")
    private String uncertaintiesJson;

    @Column(nullable = false, length = 400)
    private String disclaimer;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;

    protected AiInvestigationReport() {
    }

    public AiInvestigationReport(
            Claim claim,
            User requestedBy,
            AiReportStatus status,
            String provider,
            String modelName,
            String embeddingModel,
            boolean usedRag
    ) {
        this.claim = claim;
        this.requestedBy = requestedBy;
        this.status = status;
        this.provider = provider;
        this.modelName = modelName;
        this.embeddingModel = embeddingModel;
        this.usedRag = usedRag;
        this.disclaimer = DISCLAIMER;
    }

    @PrePersist
    void onCreate() {
        if (generatedAt == null) {
            generatedAt = Instant.now();
        }
    }

    public void populateContent(
            String summary,
            String extractedInformationJson,
            String inconsistenciesJson,
            String missingInformationJson,
            String investigationStepsJson,
            String evidenceReferencesJson,
            String similarClaimsJson,
            String uncertaintiesJson
    ) {
        this.summary = summary;
        this.extractedInformationJson = extractedInformationJson;
        this.inconsistenciesJson = inconsistenciesJson;
        this.missingInformationJson = missingInformationJson;
        this.investigationStepsJson = investigationStepsJson;
        this.evidenceReferencesJson = evidenceReferencesJson;
        this.similarClaimsJson = similarClaimsJson;
        this.uncertaintiesJson = uncertaintiesJson;
    }

    public void populateFailure(String errorMessage, String similarClaimsJson) {
        this.errorMessage = errorMessage == null
                ? null
                : errorMessage.length() <= 1000 ? errorMessage : errorMessage.substring(0, 1000);
        this.similarClaimsJson = similarClaimsJson;
    }

    public UUID getId() {
        return id;
    }

    public Claim getClaim() {
        return claim;
    }

    public User getRequestedBy() {
        return requestedBy;
    }

    public AiReportStatus getStatus() {
        return status;
    }

    public String getProvider() {
        return provider;
    }

    public String getModelName() {
        return modelName;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public boolean isUsedRag() {
        return usedRag;
    }

    public String getSummary() {
        return summary;
    }

    public String getExtractedInformationJson() {
        return extractedInformationJson;
    }

    public String getInconsistenciesJson() {
        return inconsistenciesJson;
    }

    public String getMissingInformationJson() {
        return missingInformationJson;
    }

    public String getInvestigationStepsJson() {
        return investigationStepsJson;
    }

    public String getEvidenceReferencesJson() {
        return evidenceReferencesJson;
    }

    public String getSimilarClaimsJson() {
        return similarClaimsJson;
    }

    public String getUncertaintiesJson() {
        return uncertaintiesJson;
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Instant getGeneratedAt() {
        return generatedAt;
    }
}
