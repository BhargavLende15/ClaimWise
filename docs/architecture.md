# ClaimWise Architecture

ClaimWise is a **modular monolith** built with Spring Boot 3.5 (Java 21) and a React 19 + TypeScript + Vite single-page application.

## High-Level System Architecture

```mermaid
flowchart LR
    UI["React + Vite SPA\n(Tailwind, TanStack Query, Recharts)"]
    Proxy["Vite Proxy / Nginx"]
    API["Spring Boot 3.5 API\n(Spring Security + JWT Cookie + CSRF)"]
    PG["PostgreSQL 16 + pgvector\n(Flyway V1-V6)"]
    FS["Persistent Upload Volume\n(/app/data/uploads)"]
    OCR["Tesseract OCR CLI\n(PDFBox + Tika)"]
    Ollama["Local Ollama\n(qwen2.5:3b, nomic-embed-text)"]

    UI --> Proxy --> API
    API --> PG
    API --> FS
    API --> OCR
    API -. "Advisory only (optional)" .-> Ollama
```

## Backend Module Boundaries (`com.claimwise`)

| Package | Responsibility |
| --- | --- |
| `identity` | Users, roles (`CUSTOMER`, `CLAIM_OFFICER`, `INVESTIGATOR`, `ADMIN`), registration, login, staff lookups, demo seeding |
| `security` | HttpOnly JWT cookie auth, `JwtAuthenticationFilter`, double-submit SPA CSRF handler, CORS, RBAC |
| `shared` | `ApiException`, `GlobalExceptionHandler`, `ErrorResponse`, `PageResponse` |
| `policy` | Insurance policies, coverages, exclusions, deductible, max limits, validity windows |
| `claim` | Claim entity, `ClaimStatusTransitions` state machine, status history, notes, approval workflow, workload |
| `document` | Secure uploads, Tika MIME validation, SHA-256 hashing, path-safe storage, PDFBox + Tesseract OCR extraction |
| `validation` | Pure deterministic 8-rule `PolicyValidationEngine` and persisted validation history |
| `fraud` | Regex document signal extraction, explainable 0–100 risk engine, fraud dashboard |
| `ai` | `AiModelProvider` abstraction, `OllamaAiModelProvider`, `ClaimVectorStore` (`pgvector` / in-memory test), `AiOutputValidator`, `DefaultClaimAIService` |
| `audit` | `@Immutable` `AuditEvent` append-only compliance logging |
| `notification` | Recipient-scoped notifications and unread count APIs |
| `analytics` | Real-time aggregations for dashboards and Recharts visualizations |

## Security Architecture

- **Authentication**: Signed HS512 JWT stored in an `HttpOnly`, `SameSite=Lax` cookie (`claimwise_access`; `Secure=true` in `prod`). Frontend never reads or stores the JWT in `localStorage`.
- **CSRF**: `CookieCsrfTokenRepository.withHttpOnlyFalse()` with `SpaCsrfTokenRequestHandler` requiring `X-XSRF-TOKEN` on state-changing requests.
- **Authorization**: Defense in depth via URL rules in `SecurityConfig`, `@PreAuthorize` on controllers, and explicit entity ownership checks inside services.
- **Document safety**: Magic-byte MIME verification via Apache Tika, UUID storage keys, normalized root-path traversal guard, and `X-Content-Type-Options: nosniff` streaming.

## Frontend Architecture (`frontend/src`)

- `api/`: Axios client and typed endpoint modules (`auth`, `policies`, `claims`, `documents`, `validation`, `fraud`, `ai`, `workflow`, `analytics`, `staff`).
- `components/`: Reusable UI primitives (`ui/`), common elements (`common/`), layout (`layout/`), and domain panels (`claims/`, `documents/`, `validation/`, `fraud/`, `ai/`, `analytics/`).
- `features/`: Auth context (`AuthProvider`) and Zod schemas (`auth/`, `claims/`).
- `pages/`: Route-level screens including the 3-panel **Claim Review Workspace** (`ClaimDetailsPage`).
- `routes/`: `AppRoutes` and role guards (`RequireAuth`, `GuestOnly`, `RequireRole`, `RequireAnyRole`).
