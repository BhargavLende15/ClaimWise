package com.claimwise.ai.service;

import com.claimwise.ai.config.AiProperties;
import com.claimwise.ai.domain.AiInvestigationReport;
import com.claimwise.ai.domain.AiReportStatus;
import com.claimwise.ai.repository.AiInvestigationReportRepository;
import com.claimwise.ai.service.AiModelProvider.EmbeddingResult;
import com.claimwise.ai.service.AiModelProvider.ProviderResult;
import com.claimwise.ai.service.AiModelProvider.StructuredInvestigationOutput;
import com.claimwise.ai.web.AiInvestigationReportResponse;
import com.claimwise.ai.web.AiInvestigationReportResponse.SimilarClaimItem;
import com.claimwise.ai.web.AiStatusResponse;
import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.claim.repository.ClaimRepository;
import com.claimwise.claim.service.ClaimService;
import com.claimwise.document.domain.ClaimDocument;
import com.claimwise.document.repository.ClaimDocumentRepository;
import com.claimwise.fraud.domain.FraudRiskAssessment;
import com.claimwise.fraud.repository.FraudRiskAssessmentRepository;
import com.claimwise.identity.domain.User;
import com.claimwise.identity.repository.UserRepository;
import com.claimwise.identity.web.UserSummaryResponse;
import com.claimwise.policy.domain.Policy;
import com.claimwise.security.UserPrincipal;
import com.claimwise.shared.exception.ApiException;
import com.claimwise.validation.domain.PolicyValidationResult;
import com.claimwise.validation.repository.PolicyValidationResultRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultClaimAIService implements ClaimAIService {

    private static final Logger log = LoggerFactory.getLogger(DefaultClaimAIService.class);
    private static final int MAX_DOC_TEXT_CHARS = 1500;

    private static final String SYSTEM_PROMPT = """
            You are an advisory insurance claim investigation assistant for ClaimWise.
            Analyze the provided claim, policy rules, uploaded document text, deterministic validation results, fraud risk signals, and historical claims.
            RULES:
            1. NEVER approve, reject, or make a final claim decision. Frame everything as observations and suggested investigation steps for a human officer.
            2. Ground every observation in the provided evidence (claim fields, document names, validation checks, fraud indicators, historical claim numbers).
            3. Explicitly list uncertainties or missing information when evidence is incomplete.
            4. Respond ONLY with a valid JSON object matching this exact schema:
            {
              "summary": "Concise factual summary (2-4 sentences)",
              "extractedInformation": { "key": "value" },
              "inconsistencies": ["..."],
              "missingInformation": ["..."],
              "investigationSteps": ["..."],
              "evidenceReferences": ["..."],
              "uncertainties": ["..."]
            }
            """;

    private final AiProperties properties;
    private final AiModelProvider modelProvider;
    private final AiOutputValidator outputValidator;
    private final ClaimVectorStore vectorStore;
    private final AiInvestigationReportRepository reportRepository;
    private final ClaimService claimService;
    private final ClaimRepository claimRepository;
    private final ClaimDocumentRepository documentRepository;
    private final PolicyValidationResultRepository validationRepository;
    private final FraudRiskAssessmentRepository fraudRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public DefaultClaimAIService(
            AiProperties properties,
            AiModelProvider modelProvider,
            AiOutputValidator outputValidator,
            ClaimVectorStore vectorStore,
            AiInvestigationReportRepository reportRepository,
            ClaimService claimService,
            ClaimRepository claimRepository,
            ClaimDocumentRepository documentRepository,
            PolicyValidationResultRepository validationRepository,
            FraudRiskAssessmentRepository fraudRepository,
            UserRepository userRepository,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.modelProvider = modelProvider;
        this.outputValidator = outputValidator;
        this.vectorStore = vectorStore;
        this.reportRepository = reportRepository;
        this.claimService = claimService;
        this.claimRepository = claimRepository;
        this.documentRepository = documentRepository;
        this.validationRepository = validationRepository;
        this.fraudRepository = fraudRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public AiStatusResponse getStatus() {
        boolean available = modelProvider.isAvailable();
        String message;
        if (!properties.enabled()) {
            message = "AI investigation is disabled via configuration (AI_ENABLED=false).";
        } else if (available) {
            message = "Connected to local Ollama (" + modelProvider.chatModel() + " / " + modelProvider.embeddingModel() + ").";
        } else {
            message = "Ollama is currently unavailable at " + properties.ollamaBaseUrl()
                    + ". Core claim processing, validation, and fraud rules continue to operate normally.";
        }
        return new AiStatusResponse(
                properties.enabled(),
                available,
                modelProvider.providerName(),
                modelProvider.chatModel(),
                modelProvider.embeddingModel(),
                properties.ollamaBaseUrl(),
                message
        );
    }

    @Override
    @Transactional
    public AiInvestigationReportResponse investigate(UUID claimId, UserPrincipal principal) {
        Claim claim = claimService.requireReadableClaim(claimId, principal);
        User actor = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authentication is required."));
        List<ClaimDocument> docs = documentRepository.findByClaim_IdOrderByCreatedAtDesc(claimId);
        Optional<PolicyValidationResult> validation = validationRepository.findFirstByClaim_IdOrderByEvaluatedAtDesc(claimId);
        Optional<FraudRiskAssessment> fraud = fraudRepository.findFirstByClaim_IdOrderByEvaluatedAtDesc(claimId);

        String embeddingSource = buildEmbeddingSource(claim, docs);
        List<SimilarClaimItem> similarClaims = retrieveSimilarClaims(claim, embeddingSource);
        boolean usedRag = similarClaims.stream().anyMatch(s -> "PGVECTOR_COSINE".equals(s.similarityMethod()));

        String userPrompt = buildInvestigationPrompt(claim, docs, validation.orElse(null), fraud.orElse(null), similarClaims);
        ProviderResult result = modelProvider.generateInvestigationJson(SYSTEM_PROMPT, userPrompt);

        if (!result.available()) {
            AiInvestigationReport report = new AiInvestigationReport(
                    claim, actor, AiReportStatus.UNAVAILABLE, modelProvider.providerName(),
                    modelProvider.chatModel(), modelProvider.embeddingModel(), usedRag
            );
            report.populateFailure(result.errorMessage(), writeJson(similarClaims));
            return toResponse(reportRepository.save(report));
        }

        if (!result.success()) {
            AiInvestigationReport report = new AiInvestigationReport(
                    claim, actor, AiReportStatus.FAILED, modelProvider.providerName(),
                    modelProvider.chatModel(), modelProvider.embeddingModel(), usedRag
            );
            report.populateFailure(result.errorMessage(), writeJson(similarClaims));
            return toResponse(reportRepository.save(report));
        }

        AiOutputValidator.ValidationOutcome validationOutcome = outputValidator.parseAndValidate(result.rawContent());
        if (!validationOutcome.valid()) {
            AiInvestigationReport report = new AiInvestigationReport(
                    claim, actor, AiReportStatus.FAILED, modelProvider.providerName(),
                    modelProvider.chatModel(), modelProvider.embeddingModel(), usedRag
            );
            report.populateFailure("AI output failed schema validation: " + validationOutcome.errorMessage(), writeJson(similarClaims));
            return toResponse(reportRepository.save(report));
        }

        StructuredInvestigationOutput out = validationOutcome.output();
        AiInvestigationReport report = new AiInvestigationReport(
                claim, actor, AiReportStatus.COMPLETED, modelProvider.providerName(),
                modelProvider.chatModel(), modelProvider.embeddingModel(), usedRag
        );
        report.populateContent(
                out.summary(),
                writeJson(out.extractedInformation()),
                writeJson(out.inconsistencies()),
                writeJson(out.missingInformation()),
                writeJson(out.investigationSteps()),
                writeJson(out.evidenceReferences()),
                writeJson(similarClaims),
                writeJson(out.uncertainties())
        );
        return toResponse(reportRepository.save(report));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AiInvestigationReportResponse> getLatest(UUID claimId, UserPrincipal principal) {
        claimService.requireReadableClaim(claimId, principal);
        return reportRepository.findFirstByClaim_IdOrderByGeneratedAtDesc(claimId)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AiInvestigationReportResponse> getHistory(UUID claimId, UserPrincipal principal) {
        claimService.requireReadableClaim(claimId, principal);
        return reportRepository.findByClaim_IdOrderByGeneratedAtDesc(claimId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean indexClaimEmbedding(UUID claimId, UserPrincipal principal) {
        Claim claim = claimService.requireReadableClaim(claimId, principal);
        List<ClaimDocument> docs = documentRepository.findByClaim_IdOrderByCreatedAtDesc(claimId);
        String source = buildEmbeddingSource(claim, docs);
        EmbeddingResult embedding = modelProvider.generateEmbedding(source);
        if (!embedding.success() || embedding.vector() == null) {
            return false;
        }
        try {
            vectorStore.upsert(claim.getId(), modelProvider.embeddingModel(), source, embedding.vector());
            return true;
        } catch (Exception ex) {
            log.warn("Failed to persist claim embedding for {}: {}", claimId, ex.getMessage());
            return false;
        }
    }

    private List<SimilarClaimItem> retrieveSimilarClaims(Claim claim, String sourceText) {
        EmbeddingResult embedding = modelProvider.generateEmbedding(sourceText);
        if (embedding.success() && embedding.vector() != null) {
            try {
                vectorStore.upsert(claim.getId(), modelProvider.embeddingModel(), sourceText, embedding.vector());
                List<ClaimVectorStore.VectorMatch> matches = vectorStore.findSimilar(
                        claim.getId(), embedding.vector(), Math.max(1, properties.ragTopK()));
                List<SimilarClaimItem> items = new ArrayList<>();
                for (ClaimVectorStore.VectorMatch match : matches) {
                    claimRepository.findById(match.claimId()).ifPresent(other -> items.add(new SimilarClaimItem(
                            other.getId(),
                            other.getClaimNumber(),
                            other.getTitle(),
                            other.getPolicy().getPolicyType().name(),
                            other.getStatus().name(),
                            other.getClaimedAmount(),
                            Math.round(match.similarityScore() * 1000.0) / 1000.0,
                            "PGVECTOR_COSINE"
                    )));
                }
                if (!items.isEmpty()) {
                    return items;
                }
            } catch (Exception ex) {
                log.debug("Vector store RAG lookup skipped: {}", ex.getMessage());
            }
        }

        // Transparent non-vector fallback when embeddings or pgvector index are not yet populated
        return claimRepository.findAll(PageRequest.of(0, 20)).getContent().stream()
                .filter(c -> !c.getId().equals(claim.getId()))
                .filter(c -> c.getStatus() != ClaimStatus.DRAFT)
                .filter(c -> c.getPolicy().getPolicyType() == claim.getPolicy().getPolicyType())
                .limit(properties.ragTopK())
                .map(other -> new SimilarClaimItem(
                        other.getId(),
                        other.getClaimNumber(),
                        other.getTitle(),
                        other.getPolicy().getPolicyType().name(),
                        other.getStatus().name(),
                        other.getClaimedAmount(),
                        0.0,
                        "POLICY_TYPE_FALLBACK"
                ))
                .toList();
    }

    private String buildEmbeddingSource(Claim claim, List<ClaimDocument> docs) {
        StringBuilder sb = new StringBuilder();
        sb.append("Policy Type: ").append(claim.getPolicy().getPolicyType())
                .append(" | Title: ").append(claim.getTitle())
                .append(" | Amount: ").append(claim.getClaimedAmount())
                .append(" | Location: ").append(claim.getIncidentLocation())
                .append(" | Description: ").append(claim.getDescription());
        for (ClaimDocument doc : docs) {
            if (doc.getExtractedText() != null && !doc.getExtractedText().isBlank()) {
                sb.append(" | Document (").append(doc.getDocumentType()).append("): ")
                        .append(truncate(doc.getExtractedText(), 600));
            }
        }
        return truncate(sb.toString(), 3000);
    }

    private String buildInvestigationPrompt(
            Claim claim,
            List<ClaimDocument> docs,
            PolicyValidationResult validation,
            FraudRiskAssessment fraud,
            List<SimilarClaimItem> similarClaims
    ) {
        Policy policy = claim.getPolicy();
        StringBuilder sb = new StringBuilder();
        sb.append("CLAIM:\n")
                .append("- Number: ").append(claim.getClaimNumber()).append("\n")
                .append("- Status: ").append(claim.getStatus()).append("\n")
                .append("- Title: ").append(claim.getTitle()).append("\n")
                .append("- Incident Date: ").append(claim.getIncidentDate()).append("\n")
                .append("- Location: ").append(claim.getIncidentLocation()).append("\n")
                .append("- Claimed Amount: $").append(claim.getClaimedAmount()).append("\n")
                .append("- Description: ").append(claim.getDescription()).append("\n\n");

        sb.append("POLICY:\n")
                .append("- Number: ").append(policy.getPolicyNumber()).append(" (").append(policy.getPolicyType()).append(", ").append(policy.getStatus()).append(")\n")
                .append("- Validity: ").append(policy.getEffectiveFrom()).append(" to ").append(policy.getEffectiveUntil()).append("\n")
                .append("- Deductible: $").append(policy.getDeductible()).append(" | Max Limit: $").append(policy.getMaxClaimLimit()).append("\n")
                .append("- Coverages: ").append(String.join("; ", policy.getCoverages())).append("\n")
                .append("- Exclusions: ").append(String.join("; ", policy.getExclusions())).append("\n\n");

        sb.append("DOCUMENTS (").append(docs.size()).append("):\n");
        if (docs.isEmpty()) {
            sb.append("- None uploaded.\n");
        } else {
            for (ClaimDocument doc : docs) {
                sb.append("- ").append(doc.getOriginalFilename()).append(" [").append(doc.getDocumentType())
                        .append(", status=").append(doc.getProcessingStatus()).append("]\n");
                if (doc.getExtractedText() != null && !doc.getExtractedText().isBlank()) {
                    sb.append("  Excerpt: ").append(truncate(doc.getExtractedText(), MAX_DOC_TEXT_CHARS)).append("\n");
                }
            }
        }
        sb.append("\n");

        if (validation != null) {
            sb.append("DETERMINISTIC VALIDATION: ").append(validation.getOverallStatus())
                    .append(" | Eligible Amount: $").append(validation.getEligibleAmount())
                    .append(" | Summary: ").append(validation.getSummary()).append("\n\n");
        }

        if (fraud != null) {
            sb.append("FRAUD RISK SIGNALS: ").append(fraud.getRiskScore()).append("/100 (")
                    .append(fraud.getRiskLevel()).append(") | ").append(fraud.getSummary()).append("\n");
            fraud.getIndicators().forEach(ind ->
                    sb.append("- ").append(ind.getTitle()).append(": ").append(ind.getExplanation()).append("\n"));
            sb.append("\n");
        }

        if (!similarClaims.isEmpty()) {
            sb.append("HISTORICAL CLAIMS:\n");
            for (SimilarClaimItem s : similarClaims) {
                sb.append("- ").append(s.claimNumber()).append(" | ").append(s.title())
                        .append(" | $").append(s.claimedAmount()).append(" | ").append(s.status())
                        .append(" (method=").append(s.similarityMethod()).append(")\n");
            }
        }
        return sb.toString();
    }

    private AiInvestigationReportResponse toResponse(AiInvestigationReport report) {
        return new AiInvestigationReportResponse(
                report.getId(),
                report.getClaim().getId(),
                report.getClaim().getClaimNumber(),
                report.getStatus(),
                report.getProvider(),
                report.getModelName(),
                report.getEmbeddingModel(),
                report.isUsedRag(),
                report.getSummary(),
                readMap(report.getExtractedInformationJson()),
                readList(report.getInconsistenciesJson()),
                readList(report.getMissingInformationJson()),
                readList(report.getInvestigationStepsJson()),
                readList(report.getEvidenceReferencesJson()),
                readSimilarClaims(report.getSimilarClaimsJson()),
                readList(report.getUncertaintiesJson()),
                report.getDisclaimer(),
                report.getErrorMessage(),
                UserSummaryResponse.from(report.getRequestedBy()),
                report.getGeneratedAt()
        );
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private Map<String, String> readMap(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<LinkedHashMap<String, String>>() {
            });
        } catch (Exception ex) {
            return Collections.emptyMap();
        }
    }

    private List<String> readList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private List<SimilarClaimItem> readSimilarClaims(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<SimilarClaimItem>>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private static String truncate(String text, int maxLen) {
        return text.length() <= maxLen ? text : text.substring(0, maxLen);
    }
}
