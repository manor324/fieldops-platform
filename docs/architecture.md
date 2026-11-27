# FieldOps Architecture & Schema Design

## System Architecture

FieldOps is structured as a **modular monolith** with strict server-side multi-tenant isolation.

```mermaid
flowchart LR
    Browser["Browser (React + TypeScript + Vite)"] -->|"Same-origin /api/* + Session Cookie + X-XSRF-TOKEN"| Proxy["Vite Dev Proxy / Nginx"]
    Proxy -->|"HTTP"| Security["Spring Security (Session + Cookie CSRF + RBAC)"]
    Security --> Controllers["REST Controllers (DTO Validation)"]
    Controllers --> Services["Domain Services (@Transactional + TenantContext)"]
    Services --> Repositories["Spring Data JPA Repositories (organisationId-scoped)"]
    Repositories --> Postgres["PostgreSQL 16 (Flyway Migrations)"]
```

## Tenant Isolation Strategy

1. **Server-Derived Context**: `TenantContext` reads `AuthenticatedMember` from Spring Security's `SecurityContext`. The active `organisationId`, `membershipId`, and `role` come exclusively from the authenticated user's database `Membership`.
2. **Zero Trust for Client IDs**: No endpoint trusts a client-supplied `organisationId` header, query parameter, or body field.
3. **Scoped Data Access**: Every tenant-owned repository query requires `organisationId` (e.g., `findByIdAndOrganisationId(id, orgId)`). Cross-tenant lookups return `404 Not Found` to prevent UUID enumeration.
4. **Cross-Tenant Referential Checks**: Work-order category selection and employee assignment verify that the target category/member belongs to the same `organisationId`.

## Work Order State Machine

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> ASSIGNED: Assign / Transition (Admin, Manager)
    OPEN --> CANCELLED: Cancel (Admin, Manager)
    ASSIGNED --> IN_PROGRESS: Start Work (Admin, Manager, Staff)
    ASSIGNED --> OPEN: Unassign (Admin, Manager)
    ASSIGNED --> CANCELLED: Cancel (Admin, Manager)
    IN_PROGRESS --> BLOCKED: Mark Blocked (Admin, Manager, Staff)
    IN_PROGRESS --> COMPLETED: Complete (Admin, Manager, Staff)
    IN_PROGRESS --> CANCELLED: Cancel (Admin, Manager)
    BLOCKED --> IN_PROGRESS: Resume (Admin, Manager, Staff)
    BLOCKED --> CANCELLED: Cancel (Admin, Manager)
    COMPLETED --> [*]
    CANCELLED --> [*]
```

## Database Design Decisions

- **UUID Primary Keys**: All tables use `UUID` primary keys to avoid sequential ID enumeration across tenants.
- **Membership-Referenced Actors**: `work_orders`, `work_order_comments`, and `audit_events` reference `memberships(id)` rather than `users(id)` directly so every action is anchored to an organisation-scoped membership.
- **Optimistic Locking**: `work_orders.version` (`@Version`) prevents silent overwrites during concurrent updates or transitions.
- **Append-Only Audit Log**: `audit_events` has no update or delete endpoints in the API.
