# FieldOps

**Multi-Tenant Business Operations and Work Order Management Platform**

FieldOps is a full-stack, multi-tenant web application for service and maintenance companies to coordinate maintenance requests, service work orders, employees, and operational activity while keeping each organisation's data strictly isolated.

> **Status**: Under active incremental development (Milestone 1 — Project Foundation).

## Technology Stack

- **Frontend**: React 18, TypeScript, Vite, Tailwind CSS, React Router, TanStack Query, Vitest, React Testing Library
- **Backend**: Java 21, Spring Boot 3.4, Spring Web, Spring Security, Spring Data JPA, Bean Validation, Flyway, Springdoc OpenAPI
- **Database**: PostgreSQL 16
- **Tooling**: Docker, Docker Compose, Maven, ESLint, Prettier

## Local Setup

1. Copy `.env.example` to `.env` and adjust values if needed.
2. Start the stack with Docker Compose:
   ```bash
   docker compose up --build
   ```
3. Access:
   - Frontend: `http://localhost:5173`
   - Backend Health: `http://localhost:8080/api/health`
   - OpenAPI / Swagger UI: `http://localhost:8080/swagger-ui.html`
