package com.claimwise.claim.service;

import com.claimwise.audit.service.AuditService;
import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.domain.ClaimNote;
import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.claim.domain.ClaimStatusHistory;
import com.claimwise.claim.domain.ClaimStatusTransitions;
import com.claimwise.claim.repository.ClaimNoteRepository;
import com.claimwise.claim.repository.ClaimRepository;
import com.claimwise.claim.repository.ClaimStatusHistoryRepository;
import com.claimwise.claim.web.ClaimDetailResponse;
import com.claimwise.claim.web.ClaimNoteResponse;
import com.claimwise.claim.web.CreateClaimNoteRequest;
import com.claimwise.claim.web.StaffWorkloadResponse;
import com.claimwise.claim.web.StaffWorkloadResponse.DecisionRequest;
import com.claimwise.claim.web.StaffWorkloadResponse.EscalateRequest;
import com.claimwise.claim.web.StaffWorkloadResponse.MemberWorkload;
import com.claimwise.identity.domain.RoleName;
import com.claimwise.identity.domain.User;
import com.claimwise.identity.repository.UserRepository;
import com.claimwise.notification.domain.NotificationType;
import com.claimwise.notification.service.NotificationService;
import com.claimwise.security.UserPrincipal;
import com.claimwise.shared.exception.ApiException;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ClaimWorkflowService {

    private static final Set<ClaimStatus> OPEN_STATUSES = EnumSet.of(
            ClaimStatus.SUBMITTED,
            ClaimStatus.DOCUMENT_PROCESSING,
            ClaimStatus.UNDER_REVIEW,
            ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED,
            ClaimStatus.INVESTIGATION_REQUIRED
    );

    private final ClaimService claimService;
    private final ClaimRepository claimRepository;
    private final ClaimStatusHistoryRepository historyRepository;
    private final ClaimNoteRepository noteRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public ClaimWorkflowService(
            ClaimService claimService,
            ClaimRepository claimRepository,
            ClaimStatusHistoryRepository historyRepository,
            ClaimNoteRepository noteRepository,
            UserRepository userRepository,
            AuditService auditService,
            NotificationService notificationService
    ) {
        this.claimService = claimService;
        this.claimRepository = claimRepository;
        this.historyRepository = historyRepository;
        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public ClaimDetailResponse requestAdditionalInfo(UUID claimId, DecisionRequest request, UserPrincipal principal) {
        String reason = requireReason(request.reason());
        Claim claim = claimService.requireReadableClaim(claimId, principal);
        User actor = findActor(principal.getId());
        ClaimStatus from = transitionChecked(claim, ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED);
        Claim saved = claimRepository.save(claim);

        historyRepository.save(new ClaimStatusHistory(saved, from, ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED, actor, reason));
        auditService.record(
                "CLAIM", saved.getId(), saved.getId(), "INFO_REQUESTED", actor, reason,
                Map.of("fromStatus", from.name(), "toStatus", ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED.name())
        );
        notificationService.notifyUser(
                saved.getCustomer(),
                saved.getId(),
                NotificationType.INFO_REQUESTED,
                "Additional information requested: " + saved.getClaimNumber(),
                reason
        );
        return ClaimDetailResponse.from(saved);
    }

    @Transactional
    public ClaimDetailResponse escalateInvestigation(UUID claimId, EscalateRequest request, UserPrincipal principal) {
        String reason = requireReason(request.reason());
        Claim claim = claimService.requireReadableClaim(claimId, principal);
        User actor = findActor(principal.getId());
        ClaimStatus from = transitionChecked(claim, ClaimStatus.INVESTIGATION_REQUIRED);

        User investigator = null;
        if (request.investigatorId() != null) {
            investigator = userRepository.findById(request.investigatorId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Investigator not found."));
            if (!investigator.isEnabled() || investigator.getRole().getName() != RoleName.INVESTIGATOR) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Selected user is not an active investigator.");
            }
            claim.assignInvestigator(investigator);
        }

        Claim saved = claimRepository.save(claim);
        historyRepository.save(new ClaimStatusHistory(saved, from, ClaimStatus.INVESTIGATION_REQUIRED, actor, reason));

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("fromStatus", from.name());
        metadata.put("toStatus", ClaimStatus.INVESTIGATION_REQUIRED.name());
        if (investigator != null) {
            metadata.put("assignedInvestigatorId", investigator.getId().toString());
        }
        auditService.record("CLAIM", saved.getId(), saved.getId(), "INVESTIGATION_ESCALATED", actor, reason, metadata);

        notificationService.notifyUser(
                saved.getCustomer(),
                saved.getId(),
                NotificationType.STATUS_CHANGED,
                "Claim under review: " + saved.getClaimNumber(),
                "Your claim has been escalated for additional investigation."
        );
        if (investigator != null) {
            notificationService.notifyUser(
                    investigator,
                    saved.getId(),
                    NotificationType.ASSIGNED,
                    "Investigation assigned: " + saved.getClaimNumber(),
                    reason
            );
        }
        return ClaimDetailResponse.from(saved);
    }

    @Transactional
    public ClaimDetailResponse completeInvestigation(
            UUID claimId,
            String recommendation,
            String findings,
            UserPrincipal principal
    ) {
        String reason = requireReason(findings);
        Claim claim = claimService.requireReadableClaim(claimId, principal);
        if (claim.getStatus() != ClaimStatus.INVESTIGATION_REQUIRED) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Only claims currently in INVESTIGATION_REQUIRED status can be returned to review.");
        }
        User actor = findActor(principal.getId());
        String normalizedRec = normalizeRecommendation(recommendation);
        ClaimStatus from = transitionChecked(claim, ClaimStatus.UNDER_REVIEW);
        Claim saved = claimRepository.save(claim);

        String note = normalizedRec != null
                ? "Investigation complete (Recommend " + formatRecommendation(normalizedRec) + "): " + reason
                : "Investigation complete: " + reason;
        historyRepository.save(new ClaimStatusHistory(saved, from, ClaimStatus.UNDER_REVIEW, actor, note));

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("fromStatus", from.name());
        metadata.put("toStatus", ClaimStatus.UNDER_REVIEW.name());
        if (normalizedRec != null) {
            metadata.put("recommendation", normalizedRec);
        }
        auditService.record("CLAIM", saved.getId(), saved.getId(), "INVESTIGATION_COMPLETED", actor, note, metadata);

        if (saved.getAssignedOfficer() != null && !saved.getAssignedOfficer().getId().equals(actor.getId())) {
            notificationService.notifyUser(
                    saved.getAssignedOfficer(),
                    saved.getId(),
                    NotificationType.STATUS_CHANGED,
                    "Investigation completed: " + saved.getClaimNumber(),
                    note
            );
        }
        return ClaimDetailResponse.from(saved);
    }

    @Transactional
    public ClaimDetailResponse approve(UUID claimId, DecisionRequest request, UserPrincipal principal) {
        String reason = requireReason(request.reason());
        Claim claim = claimService.requireReadableClaim(claimId, principal);
        User actor = findActor(principal.getId());
        ClaimStatus from = transitionChecked(claim, ClaimStatus.APPROVED);
        Claim saved = claimRepository.save(claim);

        String note = request.approvedAmount() != null
                ? "Approved ($" + request.approvedAmount() + "): " + reason
                : reason;
        historyRepository.save(new ClaimStatusHistory(saved, from, ClaimStatus.APPROVED, actor, note));

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("fromStatus", from.name());
        metadata.put("toStatus", ClaimStatus.APPROVED.name());
        if (request.approvedAmount() != null) {
            metadata.put("approvedAmount", request.approvedAmount());
        }
        auditService.record("CLAIM", saved.getId(), saved.getId(), "CLAIM_APPROVED", actor, reason, metadata);

        notificationService.notifyUser(
                saved.getCustomer(),
                saved.getId(),
                NotificationType.DECISION_RECORDED,
                "Claim approved: " + saved.getClaimNumber(),
                note
        );
        if (saved.getAssignedInvestigator() != null) {
            notificationService.notifyUser(
                    saved.getAssignedInvestigator(),
                    saved.getId(),
                    NotificationType.DECISION_RECORDED,
                    "Case approved: " + saved.getClaimNumber(),
                    "Officer recorded approval decision."
            );
        }
        return ClaimDetailResponse.from(saved);
    }

    @Transactional
    public ClaimDetailResponse reject(UUID claimId, DecisionRequest request, UserPrincipal principal) {
        String reason = requireReason(request.reason());
        Claim claim = claimService.requireReadableClaim(claimId, principal);
        User actor = findActor(principal.getId());
        ClaimStatus from = transitionChecked(claim, ClaimStatus.REJECTED);
        Claim saved = claimRepository.save(claim);

        historyRepository.save(new ClaimStatusHistory(saved, from, ClaimStatus.REJECTED, actor, reason));
        auditService.record(
                "CLAIM", saved.getId(), saved.getId(), "CLAIM_REJECTED", actor, reason,
                Map.of("fromStatus", from.name(), "toStatus", ClaimStatus.REJECTED.name())
        );
        notificationService.notifyUser(
                saved.getCustomer(),
                saved.getId(),
                NotificationType.DECISION_RECORDED,
                "Claim decision recorded: " + saved.getClaimNumber(),
                "Your claim was rejected. Reason: " + reason
        );
        return ClaimDetailResponse.from(saved);
    }

    @Transactional
    public ClaimDetailResponse settle(UUID claimId, String note, UserPrincipal principal) {
        Claim claim = claimService.requireReadableClaim(claimId, principal);
        User actor = findActor(principal.getId());
        ClaimStatus from = transitionChecked(claim, ClaimStatus.SETTLED);
        Claim saved = claimRepository.save(claim);

        String message = StringUtils.hasText(note) ? note.trim() : "Claim settlement completed and payout issued.";
        historyRepository.save(new ClaimStatusHistory(saved, from, ClaimStatus.SETTLED, actor, message));
        auditService.record(
                "CLAIM", saved.getId(), saved.getId(), "CLAIM_SETTLED", actor, message,
                Map.of("fromStatus", from.name(), "toStatus", ClaimStatus.SETTLED.name())
        );
        notificationService.notifyUser(
                saved.getCustomer(),
                saved.getId(),
                NotificationType.DECISION_RECORDED,
                "Claim settled: " + saved.getClaimNumber(),
                message
        );
        return ClaimDetailResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ClaimNoteResponse> listNotes(UUID claimId, UserPrincipal principal) {
        claimService.requireReadableClaim(claimId, principal);
        List<ClaimNote> notes = "CUSTOMER".equals(principal.getRole())
                ? noteRepository.findByClaim_IdAndInternalOnlyFalseOrderByCreatedAtDesc(claimId)
                : noteRepository.findByClaim_IdOrderByCreatedAtDesc(claimId);
        return notes.stream().map(ClaimNoteResponse::from).toList();
    }

    @Transactional
    public ClaimNoteResponse addNote(UUID claimId, CreateClaimNoteRequest request, UserPrincipal principal) {
        Claim claim = claimService.requireReadableClaim(claimId, principal);
        User actor = findActor(principal.getId());
        ClaimNote saved = noteRepository.save(new ClaimNote(claim, actor, request.content().trim(), request.internalOnly()));
        auditService.record(
                "CLAIM_NOTE", saved.getId(), claim.getId(), "NOTE_ADDED", actor,
                request.internalOnly() ? "Internal note added" : "Customer-visible note added",
                Map.of("internalOnly", request.internalOnly())
        );
        if (!request.internalOnly()) {
            notificationService.notifyUser(
                    claim.getCustomer(),
                    claim.getId(),
                    NotificationType.STATUS_CHANGED,
                    "New update on " + claim.getClaimNumber(),
                    saved.getContent()
            );
        }
        return ClaimNoteResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public StaffWorkloadResponse getWorkload() {
        long unassigned = claimRepository.countByAssignedOfficerIsNullAndStatusNot(ClaimStatus.DRAFT);
        List<MemberWorkload> officers = userRepository
                .findByRole_NameAndEnabledTrueOrderByFirstNameAscLastNameAsc(RoleName.CLAIM_OFFICER)
                .stream()
                .map(u -> new MemberWorkload(
                        u.getId(),
                        u.getFirstName() + " " + u.getLastName(),
                        u.getEmail(),
                        u.getRole().getName(),
                        claimRepository.countByAssignedOfficer_IdAndStatusIn(u.getId(), OPEN_STATUSES),
                        claimRepository.countByAssignedOfficer_Id(u.getId())
                ))
                .toList();

        List<MemberWorkload> investigators = userRepository
                .findByRole_NameAndEnabledTrueOrderByFirstNameAscLastNameAsc(RoleName.INVESTIGATOR)
                .stream()
                .map(u -> new MemberWorkload(
                        u.getId(),
                        u.getFirstName() + " " + u.getLastName(),
                        u.getEmail(),
                        u.getRole().getName(),
                        claimRepository.countByAssignedInvestigator_IdAndStatus(u.getId(), ClaimStatus.INVESTIGATION_REQUIRED),
                        claimRepository.countByAssignedInvestigator_Id(u.getId())
                ))
                .toList();

        return new StaffWorkloadResponse(unassigned, officers, investigators);
    }

    private ClaimStatus transitionChecked(Claim claim, ClaimStatus target) {
        ClaimStatus from = claim.getStatus();
        if (!ClaimStatusTransitions.isAllowed(from, target)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Cannot transition claim from " + from + " to " + target + ".");
        }
        claim.transitionTo(target);
        return from;
    }

    private String requireReason(String raw) {
        if (!StringUtils.hasText(raw)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A reason or remark is required for this decision.");
        }
        return raw.trim();
    }

    private String normalizeRecommendation(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String upper = raw.trim().toUpperCase(java.util.Locale.ROOT);
        if (!Set.of("APPROVE", "REJECT", "REQUEST_INFO").contains(upper)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Recommendation must be one of APPROVE, REJECT, or REQUEST_INFO.");
        }
        return upper;
    }

    private String formatRecommendation(String recommendation) {
        return switch (recommendation) {
            case "APPROVE" -> "approve";
            case "REJECT" -> "reject";
            case "REQUEST_INFO" -> "additional info";
            default -> recommendation.toLowerCase(java.util.Locale.ROOT);
        };
    }

    private User findActor(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authentication is required."));
    }
}
