# ClaimWise

Intelligent insurance claim processing and investigation. Phase 1 provides registration, login, logout, and role-based workspaces.

## Local stack

- Backend: Java 21 bytecode, Spring Boot 3.5, PostgreSQL, Flyway
- Frontend: React, TypeScript, Vite, Tailwind CSS, shadcn-style components
- Database: Docker Compose publishes PostgreSQL on port **5433** so it does not collide with a local PostgreSQL install on 5432

## Run

```powershell
docker compose up -d
cd backend
mvn spring-boot:run
```

In a second terminal:

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. API docs are at http://localhost:8080/swagger-ui.html. Health is at http://localhost:8080/actuator/health.

## Demo accounts

These users are created only for the default local configuration and the test profiles. Password: `ClaimWise#2026`

| Role | Email |
| --- | --- |
| Customer | customer@claimwise.test |
| Claim officer | officer@claimwise.test |
| Investigator | investigator@claimwise.test |
| Administrator | admin@claimwise.test |

Self-registration always creates a customer. The client cannot choose another role.

## Authentication

The API stores the signed session in an HttpOnly, SameSite=Lax cookie named `claimwise_access`. The React app never reads the token. The Vite dev server proxies `/api` and `/actuator` to port 8080, so the browser treats the UI and API as one origin and will send the cookie.

State-changing requests also require the `XSRF-TOKEN` cookie and `X-XSRF-TOKEN` header. Axios sends that header automatically.

The local JWT secret in `application.yml` is a development default. Production must run with `SPRING_PROFILES_ACTIVE=prod` and set `JWT_SECRET`, `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, and `CORS_ALLOWED_ORIGINS`. See `.env.example`. Do not deploy the development secret.

A refresh logs the user out only after the cookie expires (two hours by default). Closing the browser does not clear the cookie. There is no separate refresh token in this phase.
