package com.claimwise.validation.web;

import com.claimwise.security.UserPrincipal;
import com.claimwise.validation.service.PolicyValidationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/claims/{claimId}/validation")
@Tag(name = "Policy validation")
public class PolicyValidationController {

    private final PolicyValidationService validationService;

    public PolicyValidationController(PolicyValidationService validationService) {
        this.validationService = validationService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Run and persist deterministic policy validation for a claim")
    public PolicyValidationResponse run(
            @PathVariable UUID claimId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return validationService.evaluateAndPersist(claimId, principal);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Get the latest persisted policy validation result for a claim")
    public ResponseEntity<PolicyValidationResponse> latest(
            @PathVariable UUID claimId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return validationService.getLatest(claimId, principal)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/history")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Get persisted policy validation history for a claim")
    public List<PolicyValidationResponse> history(
            @PathVariable UUID claimId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return validationService.getHistory(claimId, principal);
    }
}
