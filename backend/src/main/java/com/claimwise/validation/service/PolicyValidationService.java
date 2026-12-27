package com.claimwise.validation.service;

import com.claimwise.claim.domain.Claim;
import com.claimwise.claim.service.ClaimService;
import com.claimwise.document.domain.ClaimDocument;
import com.claimwise.document.repository.ClaimDocumentRepository;
import com.claimwise.identity.domain.User;
import com.claimwise.identity.repository.UserRepository;
import com.claimwise.security.UserPrincipal;
import com.claimwise.shared.exception.ApiException;
import com.claimwise.validation.domain.PolicyValidationResult;
import com.claimwise.validation.repository.PolicyValidationResultRepository;
import com.claimwise.validation.web.PolicyValidationResponse;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PolicyValidationService {

    private final PolicyValidationResultRepository validationRepository;
    private final ClaimService claimService;
    private final ClaimDocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final PolicyValidationEngine engine;

    public PolicyValidationService(
            PolicyValidationResultRepository validationRepository,
            ClaimService claimService,
            ClaimDocumentRepository documentRepository,
            UserRepository userRepository,
            PolicyValidationEngine engine
    ) {
        this.validationRepository = validationRepository;
        this.claimService = claimService;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.engine = engine;
    }

    @Transactional
    public PolicyValidationResponse evaluateAndPersist(UUID claimId, UserPrincipal principal) {
        Claim claim = claimService.requireReadableClaim(claimId, principal);
        List<ClaimDocument> documents = documentRepository.findByClaim_IdOrderByCreatedAtDesc(claimId);
        PolicyValidationEngine.EvaluationOutput output = engine.evaluate(claim, documents);
        User actor = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authentication is required."));

        PolicyValidationResult entity = new PolicyValidationResult(
                claim,
                claim.getPolicy(),
                actor,
                output.overallStatus(),
                output.claimedAmount(),
                output.deductibleApplied(),
                output.maxClaimLimit(),
                output.coverageAmount(),
                output.eligibleAmount(),
                output.summary()
        );
        for (PolicyValidationEngine.RuleCheck check : output.checks()) {
            entity.addCheck(check.ruleCode(), check.label(), check.status(), check.message(), check.displayOrder());
        }
        return PolicyValidationResponse.from(validationRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public Optional<PolicyValidationResponse> getLatest(UUID claimId, UserPrincipal principal) {
        claimService.requireReadableClaim(claimId, principal);
        return validationRepository.findFirstByClaim_IdOrderByEvaluatedAtDesc(claimId)
                .map(PolicyValidationResponse::from);
    }

    @Transactional(readOnly = true)
    public List<PolicyValidationResponse> getHistory(UUID claimId, UserPrincipal principal) {
        claimService.requireReadableClaim(claimId, principal);
        return validationRepository.findByClaim_IdOrderByEvaluatedAtDesc(claimId)
                .stream()
                .map(PolicyValidationResponse::from)
                .toList();
    }
}
