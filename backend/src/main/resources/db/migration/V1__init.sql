-- FieldOps Initial Relational Schema
-- Multi-tenant business operations & work order management

CREATE TABLE organisations (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    default_priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    default_due_days INTEGER NOT NULL DEFAULT 7,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_org_default_priority CHECK (default_priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    CONSTRAINT chk_org_default_due_days CHECK (default_due_days >= 1 AND default_due_days <= 365)
);

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE memberships (
    id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role VARCHAR(20) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_memberships_org_user UNIQUE (organisation_id, user_id),
    CONSTRAINT chk_memberships_role CHECK (role IN ('ADMIN', 'MANAGER', 'STAFF'))
);

CREATE INDEX idx_memberships_org_id ON memberships(organisation_id);
CREATE INDEX idx_memberships_user_id ON memberships(user_id);

CREATE TABLE work_order_categories (
    id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations(id) ON DELETE CASCADE,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_categories_org_name UNIQUE (organisation_id, name)
);

CREATE INDEX idx_categories_org_id ON work_order_categories(organisation_id);

CREATE TABLE work_orders (
    id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations(id) ON DELETE CASCADE,
    category_id UUID NOT NULL REFERENCES work_order_categories(id),
    created_by_membership_id UUID NOT NULL REFERENCES memberships(id),
    assigned_to_membership_id UUID REFERENCES memberships(id),
    title VARCHAR(160) NOT NULL,
    description TEXT NOT NULL,
    priority VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    location VARCHAR(200) NOT NULL,
    due_date DATE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_wo_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    CONSTRAINT chk_wo_status CHECK (status IN ('OPEN', 'ASSIGNED', 'IN_PROGRESS', 'BLOCKED', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_wo_org_status ON work_orders(organisation_id, status);
CREATE INDEX idx_wo_org_priority ON work_orders(organisation_id, priority);
CREATE INDEX idx_wo_org_assignee ON work_orders(organisation_id, assigned_to_membership_id);
CREATE INDEX idx_wo_org_due_date ON work_orders(organisation_id, due_date);
CREATE INDEX idx_wo_org_created_at ON work_orders(organisation_id, created_at DESC);

CREATE TABLE work_order_comments (
    id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations(id) ON DELETE CASCADE,
    work_order_id UUID NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
    author_membership_id UUID NOT NULL REFERENCES memberships(id),
    body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_wo_comments_org_wo ON work_order_comments(organisation_id, work_order_id, created_at ASC);

CREATE TABLE audit_events (
    id UUID PRIMARY KEY,
    organisation_id UUID NOT NULL REFERENCES organisations(id) ON DELETE CASCADE,
    work_order_id UUID REFERENCES work_orders(id) ON DELETE SET NULL,
    actor_membership_id UUID NOT NULL REFERENCES memberships(id),
    action_type VARCHAR(40) NOT NULL,
    summary VARCHAR(255) NOT NULL,
    details_json TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_org_created_at ON audit_events(organisation_id, created_at DESC);
CREATE INDEX idx_audit_org_wo ON audit_events(organisation_id, work_order_id, created_at DESC);
