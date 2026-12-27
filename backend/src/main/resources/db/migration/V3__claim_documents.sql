CREATE TABLE claim_documents (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL REFERENCES claims (id) ON DELETE CASCADE,
    uploaded_by_id UUID NOT NULL REFERENCES users (id),
    document_type VARCHAR(40) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    storage_key VARCHAR(255) NOT NULL UNIQUE,
    content_type VARCHAR(80) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256_hash VARCHAR(64) NOT NULL,
    processing_status VARCHAR(30) NOT NULL,
    extraction_method VARCHAR(30) NOT NULL,
    extracted_text TEXT,
    processing_error VARCHAR(1000),
    page_count INTEGER,
    processed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT chk_claim_doc_size CHECK (size_bytes > 0)
);

CREATE INDEX idx_claim_documents_claim_id ON claim_documents (claim_id);
CREATE INDEX idx_claim_documents_sha256_hash ON claim_documents (sha256_hash);
CREATE INDEX idx_claim_documents_processing_status ON claim_documents (processing_status);
