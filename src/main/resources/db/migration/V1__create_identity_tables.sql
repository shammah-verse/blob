-- Identity foundation: users, organizations and the membership join table.
-- Multi-tenancy is anchored here: every tenant-scoped table references an
-- organization, and organization_members resolves which users may act inside it.

CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE users (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    email       VARCHAR(255) NOT NULL,
    password    VARCHAR(255) NOT NULL,
    full_name   VARCHAR(255),
    -- System-level role: SYSTEM_ADMIN or MEMBER. Organization-scoped roles
    -- (e.g. ORGANIZATION_OWNER) live on organization_members.role.
    role        VARCHAR(50)  NOT NULL DEFAULT 'MEMBER',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at  TIMESTAMPTZ
);

-- Case-insensitive uniqueness of active emails. Soft-deleted rows are excluded
-- so an address can be reused after an account is removed.
CREATE UNIQUE INDEX ux_users_email_active
    ON users (lower(email))
    WHERE deleted_at IS NULL;

CREATE TABLE organizations (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(255) NOT NULL,
    slug        VARCHAR(255) NOT NULL,
    description TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at  TIMESTAMPTZ
);

CREATE UNIQUE INDEX ux_organizations_slug_active
    ON organizations (lower(slug))
    WHERE deleted_at IS NULL;

CREATE TABLE organization_members (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID        NOT NULL REFERENCES organizations (id) ON DELETE CASCADE,
    user_id         UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    -- Organization-scoped role: ORGANIZATION_OWNER or MEMBER.
    role            VARCHAR(50) NOT NULL DEFAULT 'MEMBER',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ux_organization_members UNIQUE (organization_id, user_id)
);

CREATE INDEX ix_organization_members_user ON organization_members (user_id);
CREATE INDEX ix_organization_members_org ON organization_members (organization_id);
