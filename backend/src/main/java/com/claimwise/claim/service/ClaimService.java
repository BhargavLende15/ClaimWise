package com.claimwise.claim.service;

import com.claimwise.audit.service.AuditService;
import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.claim.domain.ClaimStatusHistory;
import com.claimwise.claim.domain.ClaimStatusTransitions;
import com.claimwise.claim.repository.ClaimRepository;
import com.claimwise.claim.repository.ClaimStatusHistoryRepository;
import com.claimwise.claim.web.AssignClaimRequest;
import com.claimwise.claim.web.AssignInvestigatorRequest;
import com.claimwise.claim.web.ClaimDetailResponse;
import com.claimwise.claim.web.ClaimStatsResponse;
import com.claimwise.claim.web.ClaimStatusHistoryResponse;
import com.claimwise.claim.web.ClaimSummaryResponse;
import com.claimwise.claim.web.CreateClaimRequest;
import com.claimwise.claim.web.TransitionClaimStatusRequest;
import com.claimwise.claim.web.UpdateClaimRequest;
import com.claimwise.identity.domain.RoleName;
import com.claimwise.identity.domain.User;
import com.claimwise.identity.repository.UserRepository;
import com.claimwise.notification.domain.NotificationType;
import com.claimwise.notification.service.NotificationService;
import com.claimwise.policy.domain.Policy;
import com.claimwise.policy.domain.PolicyStatus;
import com.claimwise.policy.domain.PolicyType;
import com.claimwise.policy.service.PolicyService;
import com.claimwise.policy.repository.PolicyRepository;
import com.claimwise.security.UserPrincipal;
import com.claimwise.shared.exception.ApiException;
import com.claimwise.shared.web.PageResponse;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.security.SecureRandom;
import java.time.Year;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ClaimService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Set<ClaimStatus> OPEN_STATUSES = EnumSet.of(
            ClaimStatus.SUBMITTED,
            ClaimStatus.DOCUMENT_PROCESSING,
            ClaimStatus.UNDER_REVIEW,
            ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED,
            ClaimStatus.INVESTIGATION_REQUIRED
    );
    private static final Set<ClaimStatus> RESOLVED_STATUSES = EnumSet.of(
            ClaimStatus.APPROVED,
            ClaimStatus.REJECTED,
            ClaimStatus.SETTLED
    );
    private static final Set<ClaimStatus> NOTE_REQUIRED_STATUSES = EnumSet.of(
            ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED,
            ClaimStatus.INVESTIGATION_REQUIRED,
            ClaimStatus.APPROVED,
            ClaimStatus.REJECTED
    );

    private final ClaimRepository claimRepository;
    private final ClaimStatusHistoryRepository historyRepository;
    private final PolicyService policyService;
    private final PolicyRepository policyRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public ClaimService(
            ClaimRepository claimRepository,
            ClaimStatusHistoryRepository historyRepository,
            PolicyService policyService,
            PolicyRepository policyRepository,
            UserRepository userRepository,
            AuditService auditService,
            NotificationService notificationService
    ) {
        this.claimRepository = claimRepository;
        this.historyRepository = historyRepository;
        this.policyService = policyService;
        this.policyRepository = policyRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public ClaimDetailResponse create(CreateClaimRequest request, UserPrincipal principal) {
        Policy policy = policyService.findOrThrow(request.policyId());
        if (!policy.getCustomer().getId().equals(principal.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only submit claims against your own policies.");
        }
        User customer = findUserOrThrow(principal.getId());
        ClaimStatus initialStatus = request.submitImmediately() ? ClaimStatus.SUBMITTED : ClaimStatus.DRAFT;

        Claim claim = new Claim(
                generateClaimNumber(),
                policy,
                customer,
                initialStatus,
                request.title().trim(),
                request.description().trim(),
                request.incidentDate(),
                request.incidentLocation().trim(),
                request.claimedAmount()
        );
        Claim saved = claimRepository.save(claim);
        String note = request.submitImmediately()
                ? "Claim submitted by policyholder."
                : "Claim saved as draft.";
        recordHistory(saved, null, initialStatus, customer, note);
        auditService.record(
                "CLAIM", saved.getId(), saved.getId(),
                request.submitImmediately() ? "CLAIM_SUBMITTED" : "CLAIM_CREATED",
                customer, note,
                Map.of("status", initialStatus.name(), "claimNumber", saved.getClaimNumber())
        );
        return ClaimDetailResponse.from(saved);
    }

    @Transactional
    public ClaimDetailResponse updateDraft(UUID id, UpdateClaimRequest request, UserPrincipal principal) {
        Claim claim = findOrThrow(id);
        if (!claim.getCustomer().getId().equals(principal.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only edit your own claims.");
        }
        if (claim.getStatus() != ClaimStatus.DRAFT) {
            throw new ApiException(HttpStatus.CONFLICT, "Only draft claims can be edited.");
        }
        claim.updateDraft(
                request.title().trim(),
                request.description().trim(),
                request.incidentDate(),
                request.incidentLocation().trim(),
                request.claimedAmount()
        );
        return ClaimDetailResponse.from(claimRepository.save(claim));
    }

    @Transactional
    public ClaimDetailResponse submit(UUID id, String note, UserPrincipal principal) {
        Claim claim = findOrThrow(id);
        if (!claim.getCustomer().getId().equals(principal.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only submit your own claims.");
        }
        ClaimStatus from = claim.getStatus();
        if (from != ClaimStatus.DRAFT && from != ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Claim in status " + from + " cannot be submitted.");
        }
        User actor = findUserOrThrow(principal.getId());
        claim.transitionTo(ClaimStatus.SUBMITTED);
        Claim saved = claimRepository.save(claim);
        String historyNote = StringUtils.hasText(note)
                ? note.trim()
                : from == ClaimStatus.DRAFT
                        ? "Claim submitted by policyholder."
                        : "Additional information provided and claim resubmitted.";
        recordHistory(saved, from, ClaimStatus.SUBMITTED, actor, historyNote);
        auditService.record(
                "CLAIM", saved.getId(), saved.getId(),
                from == ClaimStatus.DRAFT ? "CLAIM_SUBMITTED" : "CLAIM_RESUBMITTED",
                actor, historyNote,
                Map.of("fromStatus", from.name(), "toStatus", ClaimStatus.SUBMITTED.name())
        );
        if (saved.getAssignedOfficer() != null) {
            notificationService.notifyUser(
                    saved.getAssignedOfficer(),
                    saved.getId(),
                    NotificationType.STATUS_CHANGED,
                    "Claim resubmitted: " + saved.getClaimNumber(),
                    historyNote
            );
        }
        return ClaimDetailResponse.from(saved);
    }

    @Transactional
    public ClaimDetailResponse transition(UUID id, TransitionClaimStatusRequest request, UserPrincipal principal) {
        Claim claim = findOrThrow(id);
        ClaimStatus from = claim.getStatus();
        ClaimStatus target = request.targetStatus();

        if (!ClaimStatusTransitions.isAllowed(from, target)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Cannot transition claim from " + from + " to " + target + ".");
        }
        String note = request.note() == null ? "" : request.note().trim();
        if (NOTE_REQUIRED_STATUSES.contains(target) && !StringUtils.hasText(note)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "A remark is required when moving a claim to " + target + ".");
        }
        User actor = findUserOrThrow(principal.getId());
        claim.transitionTo(target);
        Claim saved = claimRepository.save(claim);
        recordHistory(saved, from, target, actor, StringUtils.hasText(note) ? note : null);
        auditService.record(
                "CLAIM", saved.getId(), saved.getId(), "STATUS_TRANSITION", actor, note,
                Map.of("fromStatus", from.name(), "toStatus", target.name())
        );
        NotificationType notifType = target == ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED
                ? NotificationType.INFO_REQUESTED
                : (target == ClaimStatus.APPROVED || target == ClaimStatus.REJECTED || target == ClaimStatus.SETTLED)
                        ? NotificationType.DECISION_RECORDED
                        : NotificationType.STATUS_CHANGED;
        notificationService.notifyUser(
                saved.getCustomer(),
                saved.getId(),
                notifType,
                "Claim status updated: " + saved.getClaimNumber(),
                StringUtils.hasText(note) ? target + " — " + note : "Your claim moved to " + target + "."
        );
        return ClaimDetailResponse.from(saved);
    }

    @Transactional
    public ClaimDetailResponse assignOfficer(UUID id, AssignClaimRequest request, UserPrincipal principal) {
        Claim claim = findOrThrow(id);
        if (claim.getStatus() == ClaimStatus.DRAFT) {
            throw new ApiException(HttpStatus.CONFLICT, "Draft claims cannot be assigned until submitted.");
        }
        User officer = userRepository.findById(request.officerId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Claim officer not found."));
        if (!officer.isEnabled() || officer.getRole().getName() != RoleName.CLAIM_OFFICER) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selected user is not an active claim officer.");
        }
        User actor = findUserOrThrow(principal.getId());
        claim.assignOfficer(officer);
        Claim saved = claimRepository.save(claim);
        String defaultNote = "Assigned to claim officer " + officer.getFirstName() + " " + officer.getLastName() + ".";
        String note = StringUtils.hasText(request.note()) ? defaultNote + " " + request.note().trim() : defaultNote;
        recordHistory(saved, saved.getStatus(), saved.getStatus(), actor, note);
        auditService.record(
                "CLAIM", saved.getId(), saved.getId(), "OFFICER_ASSIGNED", actor, note,
                Map.of("officerId", officer.getId().toString(), "officerEmail", officer.getEmail())
        );
        if (!officer.getId().equals(actor.getId())) {
            notificationService.notifyUser(
                    officer,
                    saved.getId(),
                    NotificationType.ASSIGNED,
                    "Claim assigned: " + saved.getClaimNumber(),
                    note
            );
        }
        return ClaimDetailResponse.from(saved);
    }

    @Transactional
    public ClaimDetailResponse assignInvestigator(UUID id, AssignInvestigatorRequest request, UserPrincipal principal) {
        Claim claim = findOrThrow(id);
        if (claim.getStatus() == ClaimStatus.DRAFT) {
            throw new ApiException(HttpStatus.CONFLICT, "Draft claims cannot be assigned until submitted.");
        }
        User investigator = userRepository.findById(request.investigatorId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Investigator not found."));
        if (!investigator.isEnabled() || investigator.getRole().getName() != RoleName.INVESTIGATOR) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selected user is not an active investigator.");
        }
        User actor = findUserOrThrow(principal.getId());
        claim.assignInvestigator(investigator);
        Claim saved = claimRepository.save(claim);
        String defaultNote = "Assigned to investigator " + investigator.getFirstName() + " " + investigator.getLastName() + ".";
        String note = StringUtils.hasText(request.note()) ? defaultNote + " " + request.note().trim() : defaultNote;
        recordHistory(saved, saved.getStatus(), saved.getStatus(), actor, note);
        auditService.record(
                "CLAIM", saved.getId(), saved.getId(), "INVESTIGATOR_ASSIGNED", actor, note,
                Map.of("investigatorId", investigator.getId().toString(), "investigatorEmail", investigator.getEmail())
        );
        notificationService.notifyUser(
                investigator,
                saved.getId(),
                NotificationType.ASSIGNED,
                "Investigation assigned: " + saved.getClaimNumber(),
                note
        );
        return ClaimDetailResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ClaimSummaryResponse> list(
            UserPrincipal principal,
            ClaimStatus status,
            PolicyType policyType,
            String scope,
            String search,
            Pageable pageable
    ) {
        Specification<Claim> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            String role = principal.getRole();
            if ("CUSTOMER".equals(role)) {
                predicates.add(cb.equal(root.get("customer").get("id"), principal.getId()));
            } else if ("CLAIM_OFFICER".equals(role)) {
                predicates.add(cb.notEqual(root.get("status"), ClaimStatus.DRAFT));
                if ("assigned".equalsIgnoreCase(scope)) {
                    predicates.add(cb.equal(root.get("assignedOfficer").get("id"), principal.getId()));
                } else if ("unassigned".equalsIgnoreCase(scope)) {
                    predicates.add(cb.isNull(root.get("assignedOfficer")));
                }
            } else if ("INVESTIGATOR".equals(role)) {
                predicates.add(cb.or(
                        cb.equal(root.get("assignedInvestigator").get("id"), principal.getId()),
                        cb.equal(root.get("status"), ClaimStatus.INVESTIGATION_REQUIRED)
                ));
            } else if ("ADMIN".equals(role)) {
                if ("unassigned".equalsIgnoreCase(scope)) {
                    predicates.add(cb.isNull(root.get("assignedOfficer")));
                    predicates.add(cb.notEqual(root.get("status"), ClaimStatus.DRAFT));
                }
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (policyType != null) {
                Join<Claim, Policy> policyJoin = root.join("policy");
                predicates.add(cb.equal(policyJoin.get("policyType"), policyType));
            }
            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                Join<Claim, Policy> policyJoin = root.join("policy");
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("claimNumber")), pattern),
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(policyJoin.get("policyNumber")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Page<ClaimSummaryResponse> page = claimRepository.findAll(spec, pageable).map(ClaimSummaryResponse::from);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public ClaimDetailResponse getById(UUID id, UserPrincipal principal) {
        Claim claim = findOrThrow(id);
        enforceReadAccess(claim, principal);
        return ClaimDetailResponse.from(claim);
    }

    @Transactional(readOnly = true)
    public List<ClaimStatusHistoryResponse> getHistory(UUID id, UserPrincipal principal) {
        Claim claim = findOrThrow(id);
        enforceReadAccess(claim, principal);
        return historyRepository.findByClaim_IdOrderByChangedAtAsc(id)
                .stream()
                .map(ClaimStatusHistoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClaimStatsResponse getStats(UserPrincipal principal) {
        String role = principal.getRole();
        UUID userId = principal.getId();
        return switch (role) {
            case "CUSTOMER" -> new ClaimStatsResponse(
                    claimRepository.countByCustomer_Id(userId),
                    claimRepository.countByCustomer_IdAndStatusIn(userId, OPEN_STATUSES),
                    claimRepository.countByCustomer_IdAndStatusIn(userId, List.of(ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED, ClaimStatus.DRAFT)),
                    claimRepository.countByCustomer_IdAndStatusIn(userId, RESOLVED_STATUSES),
                    0,
                    0,
                    policyRepository.countByCustomer_IdAndStatus(userId, PolicyStatus.ACTIVE)
            );
            case "CLAIM_OFFICER" -> new ClaimStatsResponse(
                    claimRepository.count() - claimRepository.countByStatus(ClaimStatus.DRAFT),
                    claimRepository.countByStatusIn(OPEN_STATUSES),
                    claimRepository.countByStatusIn(List.of(ClaimStatus.SUBMITTED, ClaimStatus.UNDER_REVIEW)),
                    claimRepository.countByStatusIn(RESOLVED_STATUSES),
                    claimRepository.countByAssignedOfficer_IdAndStatusIn(userId, OPEN_STATUSES),
                    claimRepository.countByAssignedOfficerIsNullAndStatusNot(ClaimStatus.DRAFT),
                    policyRepository.countByStatus(PolicyStatus.ACTIVE)
            );
            case "INVESTIGATOR" -> new ClaimStatsResponse(
                    claimRepository.countByStatus(ClaimStatus.INVESTIGATION_REQUIRED),
                    claimRepository.countByAssignedInvestigator_Id(userId),
                    claimRepository.countByAssignedInvestigator_IdAndStatus(userId, ClaimStatus.INVESTIGATION_REQUIRED),
                    claimRepository.countByStatusIn(RESOLVED_STATUSES),
                    claimRepository.countByAssignedInvestigator_Id(userId),
                    0,
                    policyRepository.countByStatus(PolicyStatus.ACTIVE)
            );
            default -> new ClaimStatsResponse(
                    claimRepository.count(),
                    claimRepository.countByStatusIn(OPEN_STATUSES),
                    claimRepository.countByStatus(ClaimStatus.INVESTIGATION_REQUIRED),
                    claimRepository.countByStatusIn(RESOLVED_STATUSES),
                    0,
                    claimRepository.countByAssignedOfficerIsNullAndStatusNot(ClaimStatus.DRAFT),
                    policyRepository.countByStatus(PolicyStatus.ACTIVE)
            );
        };
    }

    @Transactional(readOnly = true)
    public Claim requireReadableClaim(UUID claimId, UserPrincipal principal) {
        Claim claim = findOrThrow(claimId);
        enforceReadAccess(claim, principal);
        return claim;
    }

    @Transactional(readOnly = true)
    public Claim requireUploadableClaim(UUID claimId, UserPrincipal principal) {
        Claim claim = findOrThrow(claimId);
        String role = principal.getRole();
        if ("CUSTOMER".equals(role)) {
            if (!claim.getCustomer().getId().equals(principal.getId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You do not have access to this claim.");
            }
            if (claim.getStatus() == ClaimStatus.REJECTED || claim.getStatus() == ClaimStatus.SETTLED) {
                throw new ApiException(HttpStatus.CONFLICT, "Documents cannot be uploaded to a closed claim.");
            }
            return claim;
        }
        if ("CLAIM_OFFICER".equals(role)) {
            if (claim.getStatus() == ClaimStatus.DRAFT) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Draft claims are not visible until submitted.");
            }
            return claim;
        }
        if ("ADMIN".equals(role)) {
            return claim;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to upload documents to this claim.");
    }

    private void enforceReadAccess(Claim claim, UserPrincipal principal) {
        String role = principal.getRole();
        if ("CUSTOMER".equals(role) && !claim.getCustomer().getId().equals(principal.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have access to this claim.");
        }
        if ("CLAIM_OFFICER".equals(role) && claim.getStatus() == ClaimStatus.DRAFT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Draft claims are not visible until submitted.");
        }
        if ("INVESTIGATOR".equals(role)) {
            boolean assigned = claim.getAssignedInvestigator() != null
                    && claim.getAssignedInvestigator().getId().equals(principal.getId());
            if (!assigned && claim.getStatus() != ClaimStatus.INVESTIGATION_REQUIRED) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You do not have access to this claim.");
            }
        }
    }

    private void recordHistory(Claim claim, ClaimStatus from, ClaimStatus to, User actor, String note) {
        historyRepository.save(new ClaimStatusHistory(claim, from, to, actor, note));
    }

    private Claim findOrThrow(UUID id) {
        return claimRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Claim not found."));
    }

    private User findUserOrThrow(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authentication is required."));
    }

    private String generateClaimNumber() {
        int year = Year.now().getValue();
        for (int attempt = 0; attempt < 10; attempt++) {
            String candidate = "CLM-%d-%05d".formatted(year, RANDOM.nextInt(100_000));
            if (!claimRepository.existsByClaimNumber(candidate)) {
                return candidate;
            }
        }
        return "CLM-%d-%s".formatted(year, UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
    }
}
