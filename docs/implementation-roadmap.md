# Implementation Roadmap

All 8 phases of the incremental full-stack ClaimWise roadmap are complete and verified.

| Phase | Scope | Status |
| --- | --- | --- |
| **Phase 1** | Foundation, modular monolith architecture, PostgreSQL + Flyway, JWT HttpOnly cookie + CSRF auth, RBAC, initial React SPA layout | Complete |
| **Phase 2** | Policies (coverages, exclusions, deductibles, limits, validity), Claim lifecycle state machine, assignments, status history, customer & officer UI | Complete |
| **Phase 3** | Secure uploads (PDF/JPEG/PNG), Apache Tika MIME validation, SHA-256 hashing, Apache PDFBox text extraction, Tesseract OCR fallback, preview & text viewer UI | Complete |
| **Phase 4** | Deterministic 8-rule policy validation engine, payout calculation, explainable 0–100 fraud risk detection, Fraud Risk Dashboard | Complete |
| **Phase 5** | Ollama integration (`qwen2.5:3b`, `nomic-embed-text`) behind `AiModelProvider`, PostgreSQL `pgvector` RAG, strict output validation, advisory AI panel | Complete |
| **Phase 6** | Explicit approval workflow (`request-info`, `escalate-investigation`, `approve`, `reject`, `settle`), internal/public notes, immutable audit logs, notifications, workload view | Complete |
| **Phase 7** | Live PostgreSQL analytics APIs, Recharts visualization suite, dedicated Analytics page, role-specific dashboards | Complete |
| **Phase 8** | Backend Dockerfile (with Tesseract OCR), Nginx frontend Dockerfile, Compose profiles, `render.yaml`, expanded tests, full documentation suite | Complete |

## Future Enhancements

- Object storage adapter (S3/R2) for multi-replica production document storage.
- Optional Python/Scikit-learn anomaly detection sidecar complementing rule-based fraud indicators.
- Asynchronous job queue for large batch OCR and background claim embedding indexing.
- Email/webhook notification channels alongside in-app notifications.
- Refresh token rotation and account management UI (disable/enable users, password reset).
