package com.claimwise.claim.web;

import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.claim.service.ClaimService;
import com.claimwise.policy.domain.PolicyType;
import com.claimwise.security.UserPrincipal;
import com.claimwise.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/claims")
@Validated
@Tag(name = "Claims")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Role-scoped claim and policy summary statistics")
    public ClaimStatsResponse stats(@AuthenticationPrincipal UserPrincipal principal) {
        return claimService.getStats(principal);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "List claims visible to the current user with filtering and pagination")
    public PageResponse<ClaimSummaryResponse> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) ClaimStatus status,
            @RequestParam(required = false) PolicyType policyType,
            @RequestParam(required = false) String scope,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return claimService.list(
                principal,
                status,
                policyType,
                scope,
                search,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Get claim details")
    public ClaimDetailResponse get(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return claimService.getById(id, principal);
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Get claim status history timeline")
    public List<ClaimStatusHistoryResponse> history(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return claimService.getHistory(id, principal);
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Create a draft claim or submit a claim immediately")
    public ResponseEntity<ClaimDetailResponse> create(
            @Valid @RequestBody CreateClaimRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(claimService.create(request, principal));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Update a draft claim")
    public ClaimDetailResponse updateDraft(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateClaimRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return claimService.updateDraft(id, request, principal);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Submit a draft claim or resubmit after providing additional information")
    public ClaimDetailResponse submit(
            @PathVariable UUID id,
            @RequestBody(required = false) @Valid SubmitNoteBody body,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return claimService.submit(id, body == null ? null : body.note(), principal);
    }

    @PostMapping("/{id}/transition")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "Transition a claim to a valid next status")
    public ClaimDetailResponse transition(
            @PathVariable UUID id,
            @Valid @RequestBody TransitionClaimStatusRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return claimService.transition(id, request, principal);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "Assign a claim officer to a claim")
    public ClaimDetailResponse assignOfficer(
            @PathVariable UUID id,
            @Valid @RequestBody AssignClaimRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return claimService.assignOfficer(id, request, principal);
    }

    @PostMapping("/{id}/assign-investigator")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "Assign an investigator to a claim")
    public ClaimDetailResponse assignInvestigator(
            @PathVariable UUID id,
            @Valid @RequestBody AssignInvestigatorRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return claimService.assignInvestigator(id, request, principal);
    }

    public record SubmitNoteBody(
            @Size(max = 1000, message = "Note must be at most 1000 characters.")
            String note
    ) {
    }
}
