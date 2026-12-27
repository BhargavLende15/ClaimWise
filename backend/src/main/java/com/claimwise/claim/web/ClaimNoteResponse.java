package com.claimwise.claim.web;

import com.claimwise.claim.domain.ClaimNote;
import com.claimwise.identity.web.UserSummaryResponse;
import java.time.Instant;
import java.util.UUID;

public record ClaimNoteResponse(
        UUID id,
        UUID claimId,
        UserSummaryResponse author,
        String content,
        boolean internalOnly,
        Instant createdAt
) {
    public static ClaimNoteResponse from(ClaimNote note) {
        return new ClaimNoteResponse(
                note.getId(),
                note.getClaim().getId(),
                UserSummaryResponse.from(note.getAuthor()),
                note.getContent(),
                note.isInternalOnly(),
                note.getCreatedAt()
        );
    }
}
