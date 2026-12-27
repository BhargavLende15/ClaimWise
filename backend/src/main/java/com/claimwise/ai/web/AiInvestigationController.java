package com.claimwise.ai.web;

import com.claimwise.ai.service.ClaimAIService;
import com.claimwise.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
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
@Tag(name = "AI investigation")
public class AiInvestigationController {

    private final ClaimAIService claimAIService;

    public AiInvestigationController(ClaimAIService claimAIService) {
        this.claimAIService = claimAIService;
    }

    @GetMapping("/ai/status")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Check local AI provider (Ollama) availability and configured models")
    public AiStatusResponse status() {
        return claimAIService.getStatus();
    }

    @PostMapping("/claims/{claimId}/ai-investigation")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Generate and persist an advisory AI investigation report for a claim")
    public AiInvestigationReportResponse generate(
            @PathVariable UUID claimId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return claimAIService.investigate(claimId, principal);
    }

    @GetMapping("/claims/{claimId}/ai-investigation")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Get latest persisted AI investigation report for a claim")
    public ResponseEntity<AiInvestigationReportResponse> latest(
            @PathVariable UUID claimId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return claimAIService.getLatest(claimId, principal)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/claims/{claimId}/ai-investigation/history")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Get persisted AI investigation report history for a claim")
    public List<AiInvestigationReportResponse> history(
            @PathVariable UUID claimId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return claimAIService.getHistory(claimId, principal);
    }

    @PostMapping("/claims/{claimId}/ai-investigation/index")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN')")
    @Operation(summary = "Index or refresh a claim embedding in pgvector for RAG retrieval")
    public Map<String, Object> indexEmbedding(
            @PathVariable UUID claimId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        boolean indexed = claimAIService.indexClaimEmbedding(claimId, principal);
        return Map.of("claimId", claimId, "indexed", indexed);
    }
}
