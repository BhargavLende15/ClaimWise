package com.claimwise.fraud.web;

import com.claimwise.fraud.service.FraudDetectionService;
import com.claimwise.security.UserPrincipal;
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
@RequestMapping("/api/v1")
@Tag(name = "Fraud risk detection")
public class FraudController {

    private final FraudDetectionService fraudService;

    public FraudController(FraudDetectionService fraudService) {
        this.fraudService = fraudService;
    }

    @PostMapping("/claims/{claimId}/fraud-assessment")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Run and persist an explainable fraud risk assessment for a claim")
    public FraudRiskAssessmentResponse run(
            @PathVariable UUID claimId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return fraudService.evaluateAndPersist(claimId, principal);
    }

    @GetMapping("/claims/{claimId}/fraud-assessment")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Get latest persisted fraud risk assessment for a claim")
    public ResponseEntity<FraudRiskAssessmentResponse> latest(
            @PathVariable UUID claimId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return fraudService.getLatest(claimId, principal)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/claims/{claimId}/fraud-assessment/history")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Get persisted fraud risk assessment history for a claim")
    public List<FraudRiskAssessmentResponse> history(
            @PathVariable UUID claimId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return fraudService.getHistory(claimId, principal);
    }

    @GetMapping("/fraud/dashboard")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Get fraud risk dashboard metrics and latest assessed claims")
    public FraudDashboardResponse dashboard() {
        return fraudService.getDashboard();
    }
}
