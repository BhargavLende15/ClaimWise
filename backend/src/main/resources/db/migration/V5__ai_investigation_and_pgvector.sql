CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE ai_investigation_reports (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL REFERENCES claims (id) ON DELETE CASCADE,
    requested_by_id UUID NOT NULL REFERENCES users (id),
    status VARCHAR(30) NOT NULL,
    provider VARCHAR(40) NOT NULL,
    model_name VARCHAR(80) NOT NULL,
    embedding_model VARCHAR(80),
    used_rag BOOLEAN NOT NULL DEFAULT FALSE,
    summary TEXT,
    extracted_information_json TEXT,
    inconsistencies_json TEXT,
    missing_information_json TEXT,
    investigation_steps_json TEXT,
    evidence_references_json TEXT,
    similar_claims_json TEXT,
    uncertainties_json TEXT,
    disclaimer VARCHAR(400) NOT NULL,
    error_message VARCHAR(1000),
    generated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_ai_reports_claim_id_at ON ai_investigation_reports (claim_id, generated_at);
CREATE INDEX idx_ai_reports_status ON ai_investigation_reports (status);

CREATE TABLE claim_embeddings (
    claim_id UUID PRIMARY KEY REFERENCES claims (id) ON DELETE CASCADE,
    model_name VARCHAR(80) NOT NULL,
    source_text TEXT NOT NULL,
    embedding vector(768) NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_claim_embeddings_hnsw ON claim_embeddings USING hnsw (embedding vector_cosine_ops);
