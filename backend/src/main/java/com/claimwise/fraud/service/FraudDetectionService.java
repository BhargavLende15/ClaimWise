package com.claimwise.fraud.service;

import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.claim.repository.ClaimRepository;
import com.claimwise.claim.service.ClaimService;
import com.claimwise.document.domain.ClaimDocument;
import com.claimwise.document.repository.ClaimDocumentRepository;
import com.claimwise.fraud.domain.FraudRiskAssessment;
import com.claimwise.fraud.domain.RiskLevel;
import com.claimwise.fraud.repository.FraudRiskAssessmentRepository;
import com.claimwise.fraud.web.FraudDashboardResponse;
import com.claimwise.fraud.web.FraudRiskAssessmentResponse;
import com.claimwise.identity.domain.User;
import com.claimwise.identity.repository.UserRepository;
import com.claimwise.policy.domain.Policy;
import com.claimwise.security.UserPrincipal;
import com.claimwise.shared.exception.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FraudDetectionService {

    private final FraudRiskAssessmentRepository assessmentRepository;
    private final ClaimService claimService;
    private final ClaimRepository claimRepository;
    private final ClaimDocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final DocumentSignalExtractor signalExtractor;

    public FraudDetectionService(
            FraudRiskAssessmentRepository assessmentRepository,
            ClaimService claimService,
            ClaimRepository claimRepository,
            ClaimDocumentRepository documentRepository,
            UserRepository userRepository,
            DocumentSignalExtractor signalExtractor
    ) {
        this.assessmentRepository = assessmentRepository;
        this.claimService = claimService;
        this.claimRepository = claimRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.signalExtractor = signalExtractor;
    }

    @Transactional
    public FraudRiskAssessmentResponse evaluateAndPersist(UUID claimId, UserPrincipal principal) {
        Claim claim = claimService.requireReadableClaim(claimId, principal);
        List<ClaimDocument> claimDocs = documentRepository.findByClaim_IdOrderByCreatedAtDesc(claimId);
        List<IndicatorDraft> drafts = new ArrayList<>();
        int order = 0;

        // 1. Duplicate document SHA-256 hashes across claims
        for (ClaimDocument doc : claimDocs) {
            List<ClaimDocument> matches = documentRepository.findBySha256HashAndClaim_IdNot(doc.getSha256Hash(), claimId);
            if (!matches.isEmpty()) {
                String refs = matches.stream()
                        .map(m -> m.getClaim().getClaimNumber() + " (" + m.getOriginalFilename() + ")")
                        .distinct()
                        .limit(3)
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("");
                drafts.add(new IndicatorDraft(
                        "DUPLICATE_DOCUMENT_HASH",
                        "Duplicate document file detected",
                        RiskLevel.HIGH,
                        35,
                        "Uploaded file \"" + doc.getOriginalFilename()
                                + "\" has the exact same SHA-256 hash as a document attached to another claim.",
                        "Document: " + doc.getOriginalFilename() + " | Matches: " + refs,
                        order++
                ));
                break;
            }
        }

        // 2. Duplicate invoice numbers extracted from documents
        List<ClaimDocument> otherTextDocs = documentRepository.findByClaim_IdNotAndExtractedTextIsNotNull(claimId);
        Map<String, String> otherInvoiceToClaim = new LinkedHashMap<>();
        for (ClaimDocument otherDoc : otherTextDocs) {
            for (String inv : signalExtractor.extractInvoiceNumbers(otherDoc.getExtractedText())) {
                otherInvoiceToClaim.putIfAbsent(inv, otherDoc.getClaim().getClaimNumber() + " (" + otherDoc.getOriginalFilename() + ")");
            }
        }
        for (ClaimDocument doc : claimDocs) {
            Set<String> invoices = signalExtractor.extractInvoiceNumbers(doc.getExtractedText());
            Optional<String> duplicate = invoices.stream().filter(otherInvoiceToClaim::containsKey).findFirst();
            if (duplicate.isPresent()) {
                String inv = duplicate.get();
                drafts.add(new IndicatorDraft(
                        "DUPLICATE_INVOICE_NUMBER",
                        "Duplicate invoice number referenced",
                        RiskLevel.HIGH,
                        30,
                        "Invoice number \"" + inv + "\" extracted from \"" + doc.getOriginalFilename()
                                + "\" also appears in a document on another claim.",
                        "Invoice #" + inv + " | Also found in: " + otherInvoiceToClaim.get(inv),
                        order++
                ));
                break;
            }
        }

        // 3. Repeated claims within 90 days
        LocalDate windowStart = claim.getIncidentDate().minusDays(90);
        LocalDate windowEnd = claim.getIncidentDate().plusDays(90);
        List<Claim> nearbyClaims = claimRepository.findByCustomer_IdAndIdNotAndStatusNotAndIncidentDateBetween(
                claim.getCustomer().getId(),
                claimId,
                ClaimStatus.DRAFT,
                windowStart,
                windowEnd
        );
        if (nearbyClaims.size() >= 2) {
            boolean veryFrequent = nearbyClaims.size() >= 3;
            String refs = nearbyClaims.stream()
                    .map(c -> c.getClaimNumber() + " (" + c.getIncidentDate() + ")")
                    .limit(4)
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");
            drafts.add(new IndicatorDraft(
                    "REPEATED_CLAIMS",
                    "Frequent claims within 90 days",
                    veryFrequent ? RiskLevel.HIGH : RiskLevel.MEDIUM,
                    veryFrequent ? 30 : 20,
                    "Policyholder has " + nearbyClaims.size()
                            + " other submitted claim(s) within 90 days of this incident date.",
                    "Related claims: " + refs,
                    order++
            ));
        }

        // 4. Unusual claim amount (near policy max limit or well above peer average)
        Policy policy = claim.getPolicy();
        BigDecimal claimed = claim.getClaimedAmount();
        BigDecimal limit = policy.getMaxClaimLimit();
        BigDecimal limitRatio = limit.compareTo(BigDecimal.ZERO) > 0
                ? claimed.divide(limit, 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        if (limitRatio.compareTo(new BigDecimal("0.85")) >= 0) {
            int pct = limitRatio.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValue();
            drafts.add(new IndicatorDraft(
                    "UNUSUAL_CLAIM_AMOUNT",
                    "Claim amount close to or above policy limit",
                    limitRatio.compareTo(BigDecimal.ONE) > 0 ? RiskLevel.HIGH : RiskLevel.MEDIUM,
                    limitRatio.compareTo(BigDecimal.ONE) > 0 ? 25 : 20,
                    "Claimed amount ($" + claimed + ") is " + pct + "% of the policy maximum claim limit ($" + limit + ").",
                    "Policy " + policy.getPolicyNumber() + " max claim limit: $" + limit,
                    order++
            ));
        } else {
            long peerCount = claimRepository.countByPolicyTypeExcluding(
                    policy.getPolicyType(), claimId, ClaimStatus.DRAFT);
            Double peerAvg = claimRepository.averageClaimedAmountByPolicyTypeExcluding(
                    policy.getPolicyType(), claimId, ClaimStatus.DRAFT);
            if (peerCount >= 2 && peerAvg != null && peerAvg > 0) {
                BigDecimal avgBd = BigDecimal.valueOf(peerAvg).setScale(2, RoundingMode.HALF_UP);
                if (claimed.compareTo(avgBd.multiply(new BigDecimal("2.5"))) > 0) {
                    drafts.add(new IndicatorDraft(
                            "UNUSUAL_CLAIM_AMOUNT",
                            "Claim amount significantly above category average",
                            RiskLevel.MEDIUM,
                            20,
                            "Claimed amount ($" + claimed + ") exceeds 2.5× the historical average ($" + avgBd
                                    + ") across " + peerCount + " " + policy.getPolicyType() + " claims.",
                            "Peer baseline: " + peerCount + " " + policy.getPolicyType() + " claims (avg $" + avgBd + ")",
                            order++
                    ));
                }
            }
        }

        // 5. Date inconsistencies
        if (claim.getIncidentDate().isBefore(policy.getEffectiveFrom())) {
            drafts.add(new IndicatorDraft(
                    "DATE_INCONSISTENCY",
                    "Incident predates policy effective date",
                    RiskLevel.HIGH,
                    25,
                    "Incident date (" + claim.getIncidentDate() + ") is earlier than policy start date ("
                            + policy.getEffectiveFrom() + ").",
                    "Policy effective from: " + policy.getEffectiveFrom(),
                    order++
            ));
        } else if (claim.getSubmittedAt() != null) {
            LocalDate submittedDate = claim.getSubmittedAt().atZone(ZoneOffset.UTC).toLocalDate();
            long daysDelay = ChronoUnit.DAYS.between(claim.getIncidentDate(), submittedDate);
            if (daysDelay > 90) {
                drafts.add(new IndicatorDraft(
                        "DATE_INCONSISTENCY",
                        "Delayed claim reporting",
                        RiskLevel.MEDIUM,
                        15,
                        "Claim was submitted " + daysDelay + " days after the reported incident date.",
                        "Incident: " + claim.getIncidentDate() + " | Submitted: " + submittedDate,
                        order++
                ));
            }
        } else {
            for (ClaimDocument doc : claimDocs) {
                Optional<LocalDate> earlierDate = signalExtractor.extractIsoDates(doc.getExtractedText()).stream()
                        .filter(d -> d.isBefore(claim.getIncidentDate()))
                        .findFirst();
                if (earlierDate.isPresent()) {
                    drafts.add(new IndicatorDraft(
                            "DATE_INCONSISTENCY",
                            "Document date precedes incident date",
                            RiskLevel.MEDIUM,
                            20,
                            "A date (" + earlierDate.get() + ") extracted from \"" + doc.getOriginalFilename()
                                    + "\" is earlier than the reported incident date (" + claim.getIncidentDate() + ").",
                            "Document: " + doc.getOriginalFilename() + " | Date found: " + earlierDate.get(),
                            order++
                    ));
                    break;
                }
            }
        }

        // 6. Document amount vs claimed amount mismatch
        for (ClaimDocument doc : claimDocs) {
            Optional<BigDecimal> maxDocAmount = signalExtractor.extractDollarAmounts(doc.getExtractedText())
                    .stream()
                    .max(Comparator.naturalOrder());
            if (maxDocAmount.isPresent()) {
                BigDecimal docAmt = maxDocAmount.get().setScale(2, RoundingMode.HALF_UP);
                BigDecimal diff = claimed.subtract(docAmt).abs();
                BigDecimal ratio = claimed.compareTo(BigDecimal.ZERO) > 0
                        ? diff.divide(claimed, 4, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                if (ratio.compareTo(new BigDecimal("0.25")) > 0) {
                    drafts.add(new IndicatorDraft(
                            "DOCUMENT_CLAIM_MISMATCH",
                            "Amount mismatch between document and claim",
                            RiskLevel.MEDIUM,
                            20,
                            "Largest dollar amount found in \"" + doc.getOriginalFilename() + "\" ($" + docAmt
                                    + ") differs from the claimed amount ($" + claimed + ") by more than 25%.",
                            "Document: " + doc.getOriginalFilename() + " | Found: $" + docAmt + " vs Claimed: $" + claimed,
                            order
                    ));
                    break;
                }
            }
        }

        int totalScore = Math.min(100, drafts.stream().mapToInt(IndicatorDraft::scoreContribution).sum());
        RiskLevel level = RiskLevel.fromScore(totalScore);
        String summary = drafts.isEmpty()
                ? "No automated fraud risk indicators were triggered. Routine review recommended."
                : drafts.size() + " investigation signal(s) identified resulting in a " + level
                + " risk score (" + totalScore + "/100).";

        User actor = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authentication is required."));

        FraudRiskAssessment assessment = new FraudRiskAssessment(claim, actor, totalScore, level, summary);
        for (IndicatorDraft draft : drafts) {
            assessment.addIndicator(
                    draft.code(),
                    draft.title(),
                    draft.severity(),
                    draft.scoreContribution(),
                    draft.explanation(),
                    draft.evidenceReference(),
                    draft.displayOrder()
            );
        }
        return FraudRiskAssessmentResponse.from(assessmentRepository.save(assessment));
    }

    @Transactional(readOnly = true)
    public Optional<FraudRiskAssessmentResponse> getLatest(UUID claimId, UserPrincipal principal) {
        claimService.requireReadableClaim(claimId, principal);
        return assessmentRepository.findFirstByClaim_IdOrderByEvaluatedAtDesc(claimId)
                .map(FraudRiskAssessmentResponse::from);
    }

    @Transactional(readOnly = true)
    public List<FraudRiskAssessmentResponse> getHistory(UUID claimId, UserPrincipal principal) {
        claimService.requireReadableClaim(claimId, principal);
        return assessmentRepository.findByClaim_IdOrderByEvaluatedAtDesc(claimId)
                .stream()
                .map(FraudRiskAssessmentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public FraudDashboardResponse getDashboard() {
        List<FraudRiskAssessment> latest = assessmentRepository.findLatestPerClaim(PageRequest.of(0, 50));
        long high = latest.stream().filter(a -> a.getRiskLevel() == RiskLevel.HIGH).count();
        long medium = latest.stream().filter(a -> a.getRiskLevel() == RiskLevel.MEDIUM).count();
        long low = latest.stream().filter(a -> a.getRiskLevel() == RiskLevel.LOW).count();

        List<FraudDashboardResponse.FlaggedClaimItem> items = latest.stream()
                .map(a -> new FraudDashboardResponse.FlaggedClaimItem(
                        a.getId(),
                        a.getClaim().getId(),
                        a.getClaim().getClaimNumber(),
                        a.getClaim().getTitle(),
                        a.getClaim().getStatus(),
                        a.getClaim().getPolicy().getPolicyType(),
                        a.getClaim().getClaimedAmount(),
                        a.getClaim().getCustomer().getFirstName() + " " + a.getClaim().getCustomer().getLastName(),
                        a.getRiskScore(),
                        a.getRiskLevel(),
                        a.getIndicators().size(),
                        a.getSummary(),
                        a.getEvaluatedAt()
                ))
                .toList();

        return new FraudDashboardResponse(
                latest.size(),
                high,
                medium,
                low,
                FraudRiskAssessment.DISCLAIMER,
                items
        );
    }

    private record IndicatorDraft(
            String code,
            String title,
            RiskLevel severity,
            int scoreContribution,
            String explanation,
            String evidenceReference,
            int displayOrder
    ) {
    }
}
