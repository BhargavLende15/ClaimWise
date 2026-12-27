package com.claimwise.audit.domain;

import com.claimwise.identity.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Immutable
@Table(name = "audit_events")
public class AuditEvent {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "entity_type", nullable = false, length = 40)
    private String entityType;

    @Column(name = "entity_id", nullable = false)
    private UUID entityId;

    @Column(name = "claim_id")
    private UUID claimId;

    @Column(nullable = false, length = 60)
    private String action;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id", nullable = false)
    private User actor;

    @Column(name = "actor_role", nullable = false, length = 40)
    private String actorRole;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(name = "metadata_json", columnDefinition = "TEXT")
    private String metadataJson;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected AuditEvent() {
    }

    public AuditEvent(
            String entityType,
            UUID entityId,
            UUID claimId,
            String action,
            User actor,
            String actorRole,
            String reason,
            String metadataJson
    ) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.claimId = claimId;
        this.action = action;
        this.actor = actor;
        this.actorRole = actorRole;
        this.reason = reason;
        this.metadataJson = metadataJson;
    }

    @PrePersist
    void onCreate() {
        if (occurredAt == null) {
            occurredAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public String getEntityType() {
        return entityType;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public UUID getClaimId() {
        return claimId;
    }

    public String getAction() {
        return action;
    }

    public User getActor() {
        return actor;
    }

    public String getActorRole() {
        return actorRole;
    }

    public String getReason() {
        return reason;
    }

    public String getMetadataJson() {
        return metadataJson;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
