package com.claimwise.audit.web;

import com.claimwise.audit.service.AuditService;
import com.claimwise.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Audit logs")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/audit-events")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'ADMIN')")
    @Operation(summary = "List immutable audit events with filtering and pagination")
    public PageResponse<AuditEventResponse> list(
            @RequestParam(required = false) UUID claimId,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String action,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size
    ) {
        return auditService.search(
                claimId,
                entityType,
                action,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt"))
        );
    }

    @GetMapping("/claims/{claimId}/audit-events")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "List immutable audit events for a specific claim")
    public List<AuditEventResponse> listForClaim(@PathVariable UUID claimId) {
        return auditService.listForClaim(claimId);
    }
}
