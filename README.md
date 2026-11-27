# FieldOps

A multi-tenant work order and field service management application built with Spring Boot and React.

## Features

- **Multi-Tenant Isolation**: Tenant boundary is resolved on the server from the authenticated user's organization membership.
- **Role-Based Access Control**:
  - `ADMIN`: Manage organization settings, members, categories, work orders, and audit logs.
  - `MANAGER`: Create, assign, and manage work orders, and monitor dashboard metrics.
  - `STAFF`: View assigned tasks, update allowed task statuses, and post comments.
- **Work Order Lifecycle**: Managed state transitions (`OPEN` -> `ASSIGNED` -> `IN_PROGRESS` -> `BLOCKED` / `COMPLETED` / `CANCELLED`) with optimistic concurrency checks.
- **Search & Filtering**: Filter by status, priority, category, assignee, and due date with server-side pagination and sorting.
- **Audit Logging**: Append-only log tracking work order creation, updates, assignments, status transitions, and organization changes.
- **Responsive UI**: Desktop and mobile web interfaces built with Tailwind CSS.

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.4, Spring Security, Spring Data JPA, Flyway, Springdoc OpenAPI
- **Frontend**: React 18, TypeScript, Vite, Tailwind CSS, TanStack Query
- **Database**: PostgreSQL 16
- **Testing**: JUnit 5, Mockito, Spring Boot Test, Vitest, React Testing Library
- **Containerization**: Docker, Docker Compose, Nginx

## Getting Started

### Using Docker Compose

1. Copy the environment configuration:
   ```bash
   cp .env.example .env
   ```
2. Start the services:
   ```bash
   docker compose up --build
   ```
3. Access the application:
   - Frontend: `http://localhost:5173`
   - Health check: `http://localhost:8080/api/health`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`

### Manual Setup

1. Start PostgreSQL with a database named `fieldops` (user: `fieldops`, password: `fieldops_dev_password`).
2. Start the backend:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
3. Start the frontend:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

## Demo Credentials

The database migration includes pre-seeded demo accounts. Password for all accounts: `Password123!`

| Organization | Role | Email |
| :--- | :--- | :--- |
| Acme Facilities | ADMIN | admin@acme.test |
| Acme Facilities | MANAGER | manager@acme.test |
| Acme Facilities | STAFF | staff@acme.test |
| Acme Facilities | STAFF | staff2@acme.test |
| Northstar Maintenance | ADMIN | admin@northstar.test |
| Northstar Maintenance | STAFF | staff@northstar.test |

## Testing

Run backend tests:
```bash
cd backend
mvn test
```

Run frontend tests and linting:
```bash
cd frontend
npm test
npm run lint
```
