package com.claimwise.claim.web;

import com.claimwise.claim.domain.ClaimStatus;
import com.claimwise.claim.domain.ClaimStatusHistory;
import com.claimwise.identity.web.UserSummaryResponse;
import java.time.Instant;
import java.util.UUID;

public record ClaimStatusHistoryResponse(
        UUID id,
        ClaimStatus fromStatus,
        ClaimStatus toStatus,
        UserSummaryResponse changedBy,
        String note,
        Instant changedAt
) {
    public static ClaimStatusHistoryResponse from(ClaimStatusHistory history) {
        return new ClaimStatusHistoryResponse(
                history.getId(),
                history.getFromStatus(),
                history.getToStatus(),
                UserSummaryResponse.from(history.getChangedBy()),
                history.getNote(),
                history.getChangedAt()
        );
    }
}
