# Form-Builder

A multi-tenant form design and data collection platform. The architecture and planned implementation are documented in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Repository layout

- `backend/` — Spring Boot 3, Java 21, Maven API
- `frontend/` — React, Vite, TypeScript UI
- `deploy/` — local Docker Compose and deployment assets
- `docs/` — architecture documentation

  

## Local development

Prerequisites: Docker Compose, Java 21, Maven, and Node.js 20+.

1. Copy `.env.example` to `.env` and adjust values if needed.
2. Start supporting services with `docker compose -f deploy/docker-compose.yml --env-file .env up -d`.
3. Run the backend with `cd backend && ./mvnw spring-boot:run` (or `mvn spring-boot:run` if Maven is installed).
4. Run the frontend with `cd frontend && npm install && npm run dev`.

The local frontend is served by Vite and the backend defaults to port 8080. The backend health endpoint is `/actuator/health`.

This repository is being implemented in increments; consult the architecture document for the planned components and delivery order.
