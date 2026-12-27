# Database Design

PostgreSQL 16 with `pgvector` (`vector 1.0.0`), managed strictly by **Flyway** migrations (`V1`–`V6`). Hibernate runs with `ddl-auto: validate` in dev and prod.

## Migration History

| Version | File | Tables / Extensions Added |
| --- | --- | --- |
| V1 | `V1__init_identity.sql` | `roles`, `users` |
| V2 | `V2__policies_and_claims.sql` | `policies`, `policy_coverages`, `policy_exclusions`, `claims`, `claim_status_history` |
| V3 | `V3__claim_documents.sql` | `claim_documents` (with SHA-256 hash index) |
| V4 | `V4__validation_and_fraud.sql` | `policy_validation_results`, `policy_validation_checks`, `fraud_risk_assessments`, `fraud_risk_indicators` |
| V5 | `V5__ai_investigation_and_pgvector.sql` | `vector` extension, `ai_investigation_reports`, `claim_embeddings` (`vector(768)` + HNSW cosine index) |
| V6 | `V6__audit_notes_and_notifications.sql` | `audit_events`, `claim_notes`, `notifications` |

## Entity Relationship Overview

```mermaid
erDiagram
    roles ||--o{ users : assigns
    users ||--o{ policies : owns
    policies ||--o{ policy_coverages : includes
    policies ||--o{ policy_exclusions : excludes
    policies ||--o{ claims : covers
    users ||--o{ claims : submits
    claims ||--o{ claim_status_history : tracks
    claims ||--o{ claim_documents : attaches
    claims ||--o{ policy_validation_results : validates
    policy_validation_results ||--o{ policy_validation_checks : contains
    claims ||--o{ fraud_risk_assessments : assesses
    fraud_risk_assessments ||--o{ fraud_risk_indicators : explains
    claims ||--o{ ai_investigation_reports : analyzes
    claims ||--o| claim_embeddings : embeds
    claims ||--o{ claim_notes : annotates
    claims ||--o{ audit_events : audits
    users ||--o{ notifications : receives
```

## Key Integrity & Performance Design

- **Constraints**:
  - `chk_policy_amounts` & `chk_policy_dates` on `policies`.
  - `chk_claim_amount` (`> 0`) on `claims`.
  - `chk_claim_doc_size` (`> 0`) on `claim_documents`.
  - `chk_fraud_risk_score` (`0..100`) on `fraud_risk_assessments`.
- **Indexes**:
  - Foreign-key and filter indexes on `customer_id`, `policy_id`, `status`, `assigned_officer_id`, `assigned_investigator_id`, `created_at`, `incident_date`.
  - `idx_claim_documents_sha256_hash` for cross-claim duplicate file detection.
  - `idx_claim_embeddings_hnsw` using `vector_cosine_ops` for approximate nearest-neighbor RAG search.
  - Composite indexes on `(claim_id, changed_at)`, `(claim_id, evaluated_at)`, `(claim_id, occurred_at)`, and `(recipient_id, is_read, created_at)`.
- **Immutability**: `audit_events` is mapped with Hibernate `@Immutable` and is strictly append-only.
- **Timezone**: All timestamps are stored and serialized in **UTC**.
