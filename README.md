# FieldOps

FieldOps is a multi-tenant work order and field service operations application designed to keep each company's operational data isolated inside a shared backend and database. Tenant identity (`organisationId`, `membershipId`, and `role`) is derived strictly on the server from the authenticated session's `Membership` across 7 relational PostgreSQL tables, combined with a 6-state work-order lifecycle engine (`OPEN`, `ASSIGNED`, `IN_PROGRESS`, `BLOCKED`, `COMPLETED`, `CANCELLED`), 3-tier RBAC (`ADMIN`, `MANAGER`, `STAFF`), JPA `@Version` optimistic concurrency locking, and an append-only JSON-delta audit trail.

## Architecture

```mermaid
flowchart LR
    Browser["Browser (React 18 + TypeScript)"] -->|"HTTPS /api/* (Session Cookie + CSRF)"| Nginx["Nginx Reverse Proxy"]
    Nginx -->|"HTTP :8080 (X-Forwarded-*)"| Backend["Spring Boot 3.4 (Java 21)"]
    Backend -->|"JPA + Flyway (organisation_id scoped)"| Postgres["PostgreSQL 16"]
```

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.4, Spring Security, Spring Data JPA, Flyway, Springdoc OpenAPI
- **Frontend**: React 18, TypeScript, Vite, Tailwind CSS, React Router, TanStack Query
- **Database**: PostgreSQL 16
- **Testing**: JUnit 5, Mockito, Spring Boot Test, Testcontainers, Vitest, React Testing Library
- **Deployment**: Docker, Docker Compose, Nginx

## Local Development

### Using Docker Compose

1. Copy `.env.example` to `.env`:
   ```bash
   cp .env.example .env
   ```
2. Start PostgreSQL, Spring Boot (`dev` profile), and the Nginx frontend:
   ```bash
   docker compose up --build
   ```
3. Endpoints:
   - Web UI: `http://localhost:5173`
   - Health check: `http://localhost:8080/api/health`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`

### Running Services Directly

1. Start PostgreSQL 16 with database `fieldops`, user `fieldops`, and password `fieldops_dev_password`.
2. Start the backend with the `dev` profile:
   ```bash
   cd backend
   SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
   ```
3. Start the Vite dev server (proxies `/api` to `http://localhost:8080`):
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

### Seeded Demo Accounts

Flyway migration `V2__seed_demo.sql` seeds two isolated organizations (*Acme Facilities* and *Northstar Maintenance*). Password for all seeded accounts: `Password123!`

| Organization | Role | Email |
| :--- | :--- | :--- |
| Acme Facilities | ADMIN | `admin@acme.test` |
| Acme Facilities | MANAGER | `manager@acme.test` |
| Acme Facilities | STAFF | `staff@acme.test` |
| Acme Facilities | STAFF | `staff2@acme.test` |
| Northstar Maintenance | ADMIN | `admin@northstar.test` |
| Northstar Maintenance | STAFF | `staff@northstar.test` |

## Screenshots

- **Operational Dashboard**: `docs/screenshots/dashboard.png`
- **Work Order Detail & Workflow Actions**: `docs/screenshots/work-order-detail.png`

## Testing

### Commands

```bash
# Backend unit and PostgreSQL integration tests
cd backend && mvn -B test

# Frontend typecheck, production build, Vitest suite, and ESLint
cd frontend && npm run build && npm test && npm run lint
```

### Verified Test Suite Summary

| Test Suite | Count | What It Verifies |
| :--- | :---: | :--- |
| `WorkOrderTransitionPolicyTest` | 4 | 6-state transition rules, terminal state guards, and `STAFF` transition limits |
| `ProdConfigValidatorTest` | 2 | Fail-fast validation of missing secrets, dev password placeholders, and wildcard CORS in `prod` |
| `HealthControllerIntegrationTest` | 1 | Live PostgreSQL connectivity and Flyway schema migration via `/api/health` |
| `AuthAndRbacIntegrationTest` | 5 | Session login/logout, `401` unauthenticated denial, `400` validation errors, and `403` RBAC checks |
| `TenantIsolationIntegrationTest` | 3 | Cross-tenant read/write/assignment denial and rejection of client-supplied `organisationId` values |
| `WorkOrderWorkflowIntegrationTest` | 1 | End-to-end creation, assignment, transitions, comments, audit events, and dashboard counts |
| `ConcurrencyAndRollbackIntegrationTest` | 3 | JPA `@Version` race condition conflict, HTTP `409` on stale version, and `@Transactional` rollback |
| `frontend/src/App.test.tsx` | 3 | Login quick-fill, role-filtered navigation (`STAFF` vs `ADMIN`), and dashboard rendering |

## Production Deployment

See [docs/ec2-deployment.md](docs/ec2-deployment.md) for the single-instance AWS EC2 deployment runbook covering security groups, `docker-compose.prod.yml`, `nginx/nginx.prod.conf` with Certbot TLS, `scripts/backup-db.sh`, and restore commands.

## Known Limitations

- **Single-Instance Deployment**: Sessions are stored in server memory (`HttpSession`), and PostgreSQL runs as a single container without replication or external session storage (such as Redis).
- **No External Identity Provider**: Authentication uses local email/password accounts with BCrypt rather than OIDC/SAML SSO.
- **Single Active Membership per Login**: Users resolve to one active organization membership per session; multi-organization switching is not implemented.
- **Demo Seed Migration**: `V2__seed_demo.sql` seeds sample organizations on initial database creation; for non-demo production databases, remove or replace demo accounts before opening traffic.
