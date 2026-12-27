# ClaimWise

**ClaimWise** is a full-stack intelligent insurance claim processing and investigation platform built incrementally with **Java 21 / Spring Boot 3.5**, **React 19 / TypeScript / Vite**, **PostgreSQL + pgvector**, **Apache PDFBox / Tika / Tesseract OCR**, and **local Ollama AI (RAG)**.

## Key Capabilities

- **Authentication & RBAC (Phase 1)**: HttpOnly `SameSite=Lax` JWT session cookie + double-submit CSRF protection (`XSRF-TOKEN` / `X-XSRF-TOKEN`), BCrypt password hashing, and enforced backend/frontend role access for `CUSTOMER`, `CLAIM_OFFICER`, `INVESTIGATOR`, and `ADMIN`.
- **Policy Management & Claim Lifecycle (Phase 2)**: Policies with coverages, exclusions, deductibles, max claim limits, and validity windows; claims state machine (`DRAFT → SUBMITTED → DOCUMENT_PROCESSING → UNDER_REVIEW → {ADDITIONAL_INFORMATION_REQUIRED, INVESTIGATION_REQUIRED, APPROVED, REJECTED} → SETTLED`); status history timeline; assignments; filtering and pagination.
- **Document Management & OCR (Phase 3)**: Drag-and-drop uploads (PDF, JPEG, PNG up to 10 MB), Apache Tika magic-byte MIME verification, SHA-256 hashing, path-traversal-guarded storage, Apache PDFBox text extraction, scanned-PDF/image Tesseract OCR with graceful fallback, inline preview, extracted text viewer, and retry/reprocess.
- **Policy Validation & Fraud Risk Detection (Phase 4)**: Deterministic 8-rule Java validation engine (ownership, status, dates, coverage alignment, exclusion screening, deductible, limits, supporting docs) calculating estimated eligible payout; explainable `0–100` fraud risk engine (`LOW` / `MEDIUM` / `HIGH`) detecting duplicate file hashes, duplicate invoice numbers, repeated claims, unusual amounts, date inconsistencies, and document-claim mismatches; dedicated Fraud Risk Dashboard.
- **Local AI Investigation & RAG (Phase 5)**: Provider-abstracted Ollama integration (`qwen2.5:3b` + `nomic-embed-text` — no paid API keys required), PostgreSQL `pgvector` HNSW cosine similarity retrieval, strict JSON output validation, mandatory advisory disclaimer, and graceful degradation when Ollama is unavailable.
- **Approval Workflow, Audit Logs & Notifications (Phase 6)**: Explicit transactional decision actions (`request-info`, `escalate-investigation`, `approve`, `reject`, `settle`) with mandatory remarks, internal vs customer-visible notes, immutable `@Immutable` audit trail, recipient-scoped notification center with live unread badge, and team workload view.
- **Analytics & Dashboards (Phase 7)**: Live PostgreSQL-backed Recharts analytics (status distribution, monthly claim trends, exposure by policy type, fraud risk donut, officer workload, average processing time, and potential payout estimates).
- **Docker, Deployment & Docs (Phase 8)**: Multi-stage Dockerfiles (Tesseract included in backend image), Compose profiles (`postgres`, `ai`, `full`), Render blueprint (`render.yaml`), and comprehensive documentation under `docs/`.

## Quick Start (Local Development)

### 1. Start PostgreSQL (with pgvector on port `5433`)
```powershell
docker compose up -d
```

### 2. Run the backend (port `8081`)
```powershell
cd backend
mvn spring-boot:run
```
Optional local Ollama setup:
```powershell
ollama pull qwen2.5:3b
ollama pull nomic-embed-text
```

### 3. Run the frontend (port `5173`)
```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`. Swagger UI: `http://localhost:8081/swagger-ui.html`. Health: `http://localhost:8081/actuator/health`.

### Run Full Stack with Docker Compose
```powershell
docker compose --profile full up --build
```
Frontend: `http://localhost:8080` · Backend: `http://localhost:8081` · PostgreSQL: `localhost:5433` · Ollama: `localhost:11434`.

## Demo Accounts (Non-Prod Only)

Password for all demo accounts: **`ClaimWise#2026`**

| Role | Email |
| --- | --- |
| Customer | `customer@claimwise.test` |
| Claim Officer | `officer@claimwise.test` |
| Investigator | `investigator@claimwise.test` |
| Administrator | `admin@claimwise.test` |

Self-registration always assigns `CUSTOMER`.

## Running Tests

```powershell
# Backend (unit, integration, and Testcontainers pgvector suite)
cd backend
mvn test

# Frontend (Vitest + TypeScript build)
cd frontend
npm test
npm run build
```

## Documentation

- [Architecture](docs/architecture.md)
- [Database Design](docs/database-design.md)
- [API Documentation](docs/api-documentation.md)
- [AI & RAG Workflow](docs/ai-workflow.md)
- [Deployment Guide](docs/deployment.md)
- [Implementation Roadmap](docs/implementation-roadmap.md)

## Security & Governance Notes

- Never commit `.env` files, JWT secrets, or production credentials.
- AI outputs are strictly advisory and never approve or reject claims automatically.
- Fraud risk scores are investigation signals only, never proof of fraud.
- Every approval, rejection, escalation, and info request records an actor, role, timestamp, and mandatory reason in `audit_events`.
