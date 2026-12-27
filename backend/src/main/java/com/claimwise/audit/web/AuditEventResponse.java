package com.claimwise.audit.web;

import com.claimwise.audit.domain.AuditEvent;
import com.claimwise.identity.web.UserSummaryResponse;
import java.time.Instant;
import java.util.UUID;

public record AuditEventResponse(
        UUID id,
        String entityType,
        UUID entityId,
        UUID claimId,
        String action,
        UserSummaryResponse actor,
        String actorRole,
        String reason,
        String metadataJson,
        Instant occurredAt
) {
    public static AuditEventResponse from(AuditEvent event) {
        return new AuditEventResponse(
                event.getId(),
                event.getEntityType(),
                event.getEntityId(),
                event.getClaimId(),
                event.getAction(),
                UserSummaryResponse.from(event.getActor()),
                event.getActorRole(),
                event.getReason(),
                event.getMetadataJson(),
                event.getOccurredAt()
        );
    }
}
