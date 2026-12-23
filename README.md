# Findback

A campus lost-and-found web application where only found items are posted, handed in to a college desk, claimed through private verification questions, and returned after desk staff verify the owner's college ID card.

## Repository layout

```text
findback/
  backend/              Spring Boot API (Java 21, Maven wrapper)
  frontend/             React + Vite web app (Step 11)
  ai-service/           FastAPI semantic search service (Step 13)
  docs/                 Project documentation
  .github/workflows/    CI workflows (Step 12)
  docker-compose.yml    Local PostgreSQL 16
  PROJECT_BRIEF.md      Single source of truth for requirements and build steps
```

## Quick start (Step 0)

1. Start local PostgreSQL:
   ```bash
   docker compose up -d
   ```
2. Run the backend (uses the `dev` profile by default):
   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```
   On Windows PowerShell, use `.\mvnw.cmd spring-boot:run`.
3. Check health:
   ```bash
   curl http://localhost:8080/actuator/health
   ```
4. Run tests:
   ```bash
   cd backend
   ./mvnw test
   ```

## Tech stack

- Backend: Java 21, Spring Boot 4.2.1, Maven wrapper
- Database: PostgreSQL 16 (Docker locally)
- Frontend, AI search, and deployment setup will be added in later steps.
