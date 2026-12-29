# API Documentation

Interactive OpenAPI documentation is available locally at `http://localhost:8081/swagger-ui.html` (OpenAPI JSON at `/v3/api-docs`). Swagger UI is disabled by default in `prod` (`SWAGGER_ENABLED=false`).

All API endpoints are prefixed with `/api/v1`. State-changing requests (`POST`, `PUT`, `PATCH`, `DELETE`) require the `X-XSRF-TOKEN` header matching the `XSRF-TOKEN` cookie.

## Authentication & Workspaces
- `POST /auth/register` — Public. Creates a `CUSTOMER` account and sets HttpOnly session cookie.
- `POST /auth/login` — Public. Authenticates and sets HttpOnly session cookie.
- `POST /auth/logout` — Clears the session cookie (`204`).
- `GET /auth/me` — Authenticated user profile.
- `GET /staff/officers`, `GET /staff/investigators` — `CLAIM_OFFICER`, `ADMIN`.
- `GET /staff/customers` — `ADMIN`.
- `GET /admin/users` — `ADMIN` (paginated).

## Policies
- `GET /policies` — All authenticated roles (scoped to own policies for `CUSTOMER`). Filters: `policyType`, `status`, `search`, `page`, `size`.
- `GET /policies/{id}` — Policy details including coverages and exclusions.
- `POST /policies` — `ADMIN`. Issue new policy.
- `PATCH /policies/{id}/status` — `ADMIN`. Update policy status.

## Claims & Workflow
- `GET /claims/stats` — Role-scoped live counts.
- `GET /claims` — Paginated, filtered (`status`, `policyType`, `scope=assigned|unassigned`, `search`). `DRAFT` claims are hidden from officers/investigators.
- `GET /claims/{id}` — Full claim details including server-driven `allowedNextStatuses`.
- `GET /claims/{id}/history` — Immutable status timeline.
- `POST /claims` — `CUSTOMER`. Create draft or submit immediately.
- `PUT /claims/{id}` — `CUSTOMER` (owner, `DRAFT` only).
- `POST /claims/{id}/submit` — `CUSTOMER` (owner, `DRAFT` or `ADDITIONAL_INFORMATION_REQUIRED`).
- `POST /claims/{id}/transition` — `CLAIM_OFFICER`, `ADMIN`. Validated lifecycle transition.
- `POST /claims/{id}/assign` — `CLAIM_OFFICER`, `ADMIN`. Assign officer.
- `POST /claims/{id}/assign-investigator` — `CLAIM_OFFICER`, `ADMIN`. Assign investigator.
- `POST /claims/{id}/request-info` — `CLAIM_OFFICER`, `ADMIN` (mandatory `reason`).
- `POST /claims/{id}/escalate-investigation` — `CLAIM_OFFICER`, `ADMIN` (mandatory `reason`, optional `investigatorId`).
- `POST /claims/{id}/complete-investigation` — `INVESTIGATOR`, `CLAIM_OFFICER`, `ADMIN` (mandatory `findings`, optional `recommendation`: `APPROVE` | `REJECT` | `REQUEST_INFO`). Returns `INVESTIGATION_REQUIRED` claim to `UNDER_REVIEW`.
- `POST /claims/{id}/approve` — `CLAIM_OFFICER`, `ADMIN` (mandatory `reason`, optional `approvedAmount`).
- `POST /claims/{id}/reject` — `CLAIM_OFFICER`, `ADMIN` (mandatory `reason`).
- `POST /claims/{id}/settle` — `CLAIM_OFFICER`, `ADMIN`.
- `GET /claims/{id}/notes` — Read notes (`internalOnly` hidden from `CUSTOMER`).
- `POST /claims/{id}/notes` — `CLAIM_OFFICER`, `INVESTIGATOR`, `ADMIN`.
- `GET /claims/workload` — `CLAIM_OFFICER`, `ADMIN`.

## Documents & OCR
- `GET /claims/{claimId}/documents` — List document metadata.
- `GET /claims/{claimId}/documents/{documentId}` — Metadata + extracted text.
- `POST /claims/{claimId}/documents` — `multipart/form-data` (`file`, `documentType`). PDF/JPEG/PNG up to 10 MB.
- `GET /claims/{claimId}/documents/{documentId}/content` — Inline stream (`?download=true` for attachment) with `X-Content-Type-Options: nosniff`.
- `POST /claims/{claimId}/documents/{documentId}/reprocess` — Retry PDF/OCR extraction.
- `DELETE /claims/{claimId}/documents/{documentId}` — `CUSTOMER` (owner on `DRAFT`/`ADDITIONAL_INFORMATION_REQUIRED`) or `ADMIN`.

## Policy Validation & Fraud Risk
- `POST /claims/{claimId}/validation` — `CLAIM_OFFICER`, `INVESTIGATOR`, `ADMIN`. Run & persist 8-rule validation.
- `GET /claims/{claimId}/validation` — Latest validation (`204` if not yet run).
- `GET /claims/{claimId}/validation/history` — Staff validation run history.
- `POST /claims/{claimId}/fraud-assessment` — `CLAIM_OFFICER`, `INVESTIGATOR`, `ADMIN`. Run & persist fraud signals.
- `GET /claims/{claimId}/fraud-assessment` — Latest assessment (`204` if not yet run).
- `GET /claims/{claimId}/fraud-assessment/history` — Risk history.
- `GET /fraud/dashboard` — `CLAIM_OFFICER`, `INVESTIGATOR`, `ADMIN`.

## AI Investigation & RAG
- `GET /ai/status` — Provider readiness and configured models.
- `POST /claims/{claimId}/ai-investigation` — Generate & persist advisory report.
- `GET /claims/{claimId}/ai-investigation` — Latest report (`204` if none).
- `GET /claims/{claimId}/ai-investigation/history` — Report history.
- `POST /claims/{claimId}/ai-investigation/index` — Upsert claim embedding into `pgvector`.

## Audit Logs, Notifications & Analytics
- `GET /audit-events` — `CLAIM_OFFICER`, `ADMIN` (paginated, filterable by `claimId`, `entityType`, `action`).
- `GET /claims/{claimId}/audit-events` — `CLAIM_OFFICER`, `INVESTIGATOR`, `ADMIN`.
- `GET /notifications`, `GET /notifications/unread-count`, `POST /notifications/{id}/read`, `POST /notifications/read-all` — Authenticated user only.
- `GET /analytics/overview` — `CLAIM_OFFICER`, `INVESTIGATOR`, `ADMIN`.
- `GET /analytics/customer-summary` — `CUSTOMER`.
