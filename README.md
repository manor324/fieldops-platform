# FieldOps

**Multi-Tenant Business Operations and Work Order Management Platform**

FieldOps is a full-stack, multi-tenant business operations platform for service and maintenance companies to coordinate maintenance requests, work orders, employees, and operational activity while keeping each organisation's users, settings, and records strictly isolated.

---

## Problem Statement & Purpose

Service and maintenance organisations need a structured way to intake maintenance requests, assign technicians, enforce controlled job workflows, and maintain an audit trail—without mixing operational data across independent companies. FieldOps demonstrates practical full-stack engineering with a modular-monolith backend, relational PostgreSQL schema, session-based authentication with CSRF protection, role-based access control, and verified multi-tenant isolation.

---

## Core Features

- **Multi-Tenant Isolation**: Organisation context is derived strictly on the server from the authenticated user's `Membership`. Every repository and service operation enforces `organisationId`.
- **Role-Based Access Control (RBAC)**:
  - `ADMIN`: Dashboard, full work order management, member management, organisation settings, work-order categories, and organisation audit log.
  - `MANAGER`: Operational dashboard, create/edit/assign/transition work orders, view staff assignments.
  - `STAFF`: View assigned work orders, update permitted statuses (`ASSIGNED → IN_PROGRESS → BLOCKED / COMPLETED`), add progress comments, view work-order activity history.
- **Controlled Work Order Lifecycle**: Enforced server-side state machine (`OPEN`, `ASSIGNED`, `IN_PROGRESS`, `BLOCKED`, `COMPLETED`, `CANCELLED`) with optimistic locking (`@Version`).
- **Filtering, Sorting & Pagination**: Server-side JPA Specifications for status, priority, category, assignee, due date range, and text search.
- **Operational Dashboard**: Live database-calculated counts (total, open, assigned, in progress, completed, overdue) and recent activity feed.
- **Append-Only Audit History**: Significant actions (creation, assignment, status transitions, edits, comments, settings/category/member changes) are recorded in `audit_events`.
- **Responsive UI**: Works across desktop and mobile smartphone browsers.

---

## Technology Stack

- **Frontend**: React 18, TypeScript, Vite, Tailwind CSS, React Router, TanStack Query, Vitest, React Testing Library, ESLint, Prettier
- **Backend**: Java 21, Spring Boot 3.4, Spring Web, Spring Security, Spring Data JPA, Bean Validation, Flyway, Springdoc OpenAPI
- **Database**: PostgreSQL 16
- **Tooling**: Docker, Docker Compose, Maven, GitHub Actions CI

---

## Architecture & Entity Relationship Diagram

See [docs/architecture.md](docs/architecture.md) for the full architecture diagram, state machine, and schema design decisions.

```mermaid
erDiagram
    ORGANISATIONS ||--o{ MEMBERSHIPS : has
    USERS ||--o{ MEMBERSHIPS : holds
    ORGANISATIONS ||--o{ WORK_ORDER_CATEGORIES : defines
    ORGANISATIONS ||--o{ WORK_ORDERS : owns
    WORK_ORDER_CATEGORIES ||--o{ WORK_ORDERS : categorises
    MEMBERSHIPS ||--o{ WORK_ORDERS : creates_or_assigned
    WORK_ORDERS ||--o{ WORK_ORDER_COMMENTS : has
    ORGANISATIONS ||--o{ AUDIT_EVENTS : scopes
    WORK_ORDERS ||--o{ AUDIT_EVENTS : tracks
```

---

## Local Setup

### Option A: Docker Compose (Recommended)

1. Copy the environment template:
   ```bash
   cp .env.example .env
   ```
2. Build and start PostgreSQL, Spring Boot backend, and Nginx/React frontend:
   ```bash
   docker compose up --build
   ```
3. Open the application:
   - **Frontend**: `http://localhost:5173`
   - **Backend Health**: `http://localhost:8080/api/health`
   - **OpenAPI / Swagger UI**: `http://localhost:8080/swagger-ui.html`
   - **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

### Option B: Local Dev Servers

1. Start PostgreSQL (e.g. `postgres:16-alpine` on port `5432` with DB `fieldops`, user `fieldops`, password `fieldops_dev_password`).
2. Run the backend:
   ```bash
   cd backend && mvn spring-boot:run
   ```
3. Run the frontend (proxies `/api` to `http://localhost:8080`):
   ```bash
   cd frontend && npm install && npm run dev
   ```

---

## Demo Accounts

Flyway migration `V2__seed_demo.sql` seeds two independent organisations. All demo accounts use password: **`Password123!`**

| Organisation | Role | Email |
| :--- | :--- | :--- |
| **Acme Facilities** | `ADMIN` | `admin@acme.test` |
| **Acme Facilities** | `MANAGER` | `manager@acme.test` |
| **Acme Facilities** | `STAFF` | `staff@acme.test` |
| **Acme Facilities** | `STAFF` | `staff2@acme.test` |
| **Northstar Maintenance** | `ADMIN` | `admin@northstar.test` |
| **Northstar Maintenance** | `STAFF` | `staff@northstar.test` |

### 6-Step Demonstration Scenario

1. Sign in as `admin@acme.test` and create a new work order.
2. Sign in as `manager@acme.test` and assign it to Samira Patel (`staff@acme.test`).
3. Sign in as `staff@acme.test`, open the assigned work order, transition it to `IN_PROGRESS` and `COMPLETED`, and add a comment.
4. Sign in as `manager@acme.test` and view the updated counts on the Operational Dashboard.
5. Sign in as `admin@acme.test` and inspect the work order's Activity History or Organisation Audit Log.
6. Sign in as `admin@northstar.test` and confirm none of Acme Facilities' work orders, members, categories, or audit events are accessible.

---

## Testing

### Backend (JUnit 5 + Spring Boot + PostgreSQL)

```bash
cd backend
mvn -B test
```

Latest observed run: **13 tests run, 0 failures, 0 errors, 0 skipped** across:
- `WorkOrderTransitionPolicyTest` (4 unit tests)
- `HealthControllerIntegrationTest` (1 integration test)
- `AuthAndRbacIntegrationTest` (4 integration tests)
- `TenantIsolationIntegrationTest` (3 integration tests)
- `WorkOrderWorkflowIntegrationTest` (1 end-to-end workflow integration test)

### Frontend (Vitest + React Testing Library + ESLint)

```bash
cd frontend
npm run build
npm test
npm run lint
```

Latest observed run: **3 tests passed (3/3)** in `src/App.test.tsx`, TypeScript/Vite build succeeded, and ESLint passed with 0 errors.

---

## Known Limitations & Security Assumptions

- **Portfolio / Local Scope**: This application is built as a software engineering portfolio project and is not hardened for internet-facing production deployment without additional infrastructure (TLS termination, secure cookie flags over HTTPS, secret management, rate limiting, and centralized log aggregation).
- **Single Active Membership per Session**: A user account currently resolves to its primary active organisation membership on login; multi-org membership switching UI is not yet implemented.
- **Session Storage**: Sessions are stored in-memory by default (`HttpSession`); horizontal scaling would require external session storage (e.g., Spring Session JDBC or Redis).

## Future Improvements

- Organisation switcher for users belonging to multiple organisations.
- Email notifications for work-order assignments and overdue alerts.
- File/photo attachments for field technician inspection reports.
- Recurring preventive-maintenance work-order schedules.
