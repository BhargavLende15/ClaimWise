# ClaimWise

ClaimWise is a full-stack insurance claim processing and investigation platform built with Java 21, Spring Boot, React, TypeScript, PostgreSQL with pgvector, Apache PDFBox, Tesseract OCR, and optional local Ollama AI.

## Features

- Role-based authentication for Customer, Claim Officer, Investigator, and Admin
- Policy management and claim lifecycle tracking with status history
- PDF, JPEG, and PNG document upload with text extraction and OCR
- Rule-based policy validation and fraud risk indicators
- Optional local AI investigation reports using Ollama and pgvector
- Approval workflow with mandatory remarks, notes, audit logs, and notifications
- Dashboards and analytics charts backed by live database data
- Docker Compose and Render deployment configuration

## Local Setup

1. Start PostgreSQL:

```powershell
docker compose up -d
```

2. Start the backend (port 8081):

```powershell
cd backend
mvn spring-boot:run
```

3. Start the frontend (port 5173):

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 in your browser.
API docs are available at http://localhost:8081/swagger-ui.html.

## Optional Ollama Setup

```powershell
ollama pull qwen2.5:3b
ollama pull nomic-embed-text
```

If Ollama is not running, the rest of the application continues to work normally.

## Docker Full Stack

```powershell
docker compose --profile full up --build -d
```

Frontend runs at http://localhost:8080 and backend runs at http://localhost:8081.

## Demo Accounts

Local development password for all demo accounts: `ClaimWise#2026`

- Customer: `customer@claimwise.test`
- Claim Officer: `officer@claimwise.test`
- Investigator: `investigator@claimwise.test`
- Admin: `admin@claimwise.test`

## Tests

```powershell
cd backend
mvn test
```

```powershell
cd frontend
npm test
npm run build
```

## Documentation

- [Architecture](docs/architecture.md)
- [Database Design](docs/database-design.md)
- [API Documentation](docs/api-documentation.md)
- [AI Workflow](docs/ai-workflow.md)
- [Deployment](docs/deployment.md)
- [Implementation Roadmap](docs/implementation-roadmap.md)
