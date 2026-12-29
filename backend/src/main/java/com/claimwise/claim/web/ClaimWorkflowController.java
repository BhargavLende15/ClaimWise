package com.claimwise.claim.web;

import com.claimwise.claim.service.ClaimWorkflowService;
import com.claimwise.claim.web.StaffWorkloadResponse.DecisionRequest;
import com.claimwise.claim.web.StaffWorkloadResponse.EscalateRequest;
import com.claimwise.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/claims")
@Tag(name = "Claim workflow & notes")
public class ClaimWorkflowController {

    private final ClaimWorkflowService workflowService;

    public ClaimWorkflowController(ClaimWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @GetMapping("/workload")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "Get active workload overview for officers and investigators")
    public StaffWorkloadResponse workload() {
        return workflowService.getWorkload();
    }

    @PostMapping("/{id}/request-info")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "Request additional information from the policyholder")
    public ClaimDetailResponse requestInfo(
            @PathVariable UUID id,
            @Valid @RequestBody DecisionRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return workflowService.requestAdditionalInfo(id, request, principal);
    }

    @PostMapping("/{id}/escalate-investigation")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "Escalate claim to investigation and optionally assign an investigator")
    public ClaimDetailResponse escalate(
            @PathVariable UUID id,
            @Valid @RequestBody EscalateRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return workflowService.escalateInvestigation(id, request, principal);
    }

    @PostMapping("/{id}/complete-investigation")
    @PreAuthorize("hasAnyRole('INVESTIGATOR', 'CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "Complete investigation and return the claim to UNDER_REVIEW with findings and optional recommendation")
    public ClaimDetailResponse completeInvestigation(
            @PathVariable UUID id,
            @Valid @RequestBody CompleteInvestigationBody request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return workflowService.completeInvestigation(id, request.recommendation(), request.findings(), principal);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "Approve a claim with mandatory remarks")
    public ClaimDetailResponse approve(
            @PathVariable UUID id,
            @Valid @RequestBody DecisionRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return workflowService.approve(id, request, principal);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "Reject a claim with mandatory reason")
    public ClaimDetailResponse reject(
            @PathVariable UUID id,
            @Valid @RequestBody DecisionRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return workflowService.reject(id, request, principal);
    }

    @PostMapping("/{id}/settle")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "Settle an approved claim")
    public ClaimDetailResponse settle(
            @PathVariable UUID id,
            @RequestBody(required = false) @Valid SettleBody body,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return workflowService.settle(id, body == null ? null : body.note(), principal);
    }

    @GetMapping("/{id}/notes")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "List claim notes (customers only see non-internal notes)")
    public List<ClaimNoteResponse> listNotes(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return workflowService.listNotes(id, principal);
    }

    @PostMapping("/{id}/notes")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Add an internal or customer-visible note to a claim")
    public ResponseEntity<ClaimNoteResponse> addNote(
            @PathVariable UUID id,
            @Valid @RequestBody CreateClaimNoteRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workflowService.addNote(id, request, principal));
    }

    public record SettleBody(
            @Size(max = 1000, message = "Note must be at most 1000 characters.")
            String note
    ) {
    }

    public record CompleteInvestigationBody(
            @jakarta.validation.constraints.NotBlank(message = "Investigation findings are required.")
            @Size(max = 1000, message = "Findings must be at most 1000 characters.")
            String findings,
            @jakarta.validation.constraints.Pattern(
                    regexp = "^(APPROVE|REJECT|REQUEST_INFO)?$",
                    message = "Recommendation must be APPROVE, REJECT, or REQUEST_INFO."
            )
            String recommendation
    ) {
    }
}
