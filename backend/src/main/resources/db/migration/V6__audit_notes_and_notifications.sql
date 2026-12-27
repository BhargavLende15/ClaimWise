CREATE TABLE audit_events (
    id UUID PRIMARY KEY,
    entity_type VARCHAR(40) NOT NULL,
    entity_id UUID NOT NULL,
    claim_id UUID REFERENCES claims (id) ON DELETE SET NULL,
    action VARCHAR(60) NOT NULL,
    actor_id UUID NOT NULL REFERENCES users (id),
    actor_role VARCHAR(40) NOT NULL,
    reason TEXT,
    metadata_json TEXT,
    occurred_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_audit_events_claim_id_at ON audit_events (claim_id, occurred_at);
CREATE INDEX idx_audit_events_entity ON audit_events (entity_type, entity_id);
CREATE INDEX idx_audit_events_actor_id_at ON audit_events (actor_id, occurred_at);
CREATE INDEX idx_audit_events_action ON audit_events (action);

CREATE TABLE claim_notes (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL REFERENCES claims (id) ON DELETE CASCADE,
    author_id UUID NOT NULL REFERENCES users (id),
    content TEXT NOT NULL,
    internal_only BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_claim_notes_claim_id_at ON claim_notes (claim_id, created_at);

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    recipient_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    claim_id UUID REFERENCES claims (id) ON DELETE CASCADE,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(600) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_notifications_recipient_read_at ON notifications (recipient_id, is_read, created_at);
