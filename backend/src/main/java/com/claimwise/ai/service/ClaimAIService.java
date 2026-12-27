package com.claimwise.ai.service;

import com.claimwise.ai.web.AiInvestigationReportResponse;
import com.claimwise.ai.web.AiStatusResponse;
import com.claimwise.security.UserPrincipal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClaimAIService {

    AiStatusResponse getStatus();

    AiInvestigationReportResponse investigate(UUID claimId, UserPrincipal principal);

    Optional<AiInvestigationReportResponse> getLatest(UUID claimId, UserPrincipal principal);

    List<AiInvestigationReportResponse> getHistory(UUID claimId, UserPrincipal principal);

    boolean indexClaimEmbedding(UUID claimId, UserPrincipal principal);
}
