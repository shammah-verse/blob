-- Project, agent and workflow tables.
--
-- Projects and workflows are tenant-scoped. Agents are platform-global
-- specialized workers (Backend, DevOps, Security, ...) shared across tenants.

CREATE TABLE projects (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID         NOT NULL REFERENCES organizations (id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    description     TEXT,
    repository_url  VARCHAR(1024),
    project_type    VARCHAR(100),
    metadata        JSONB        NOT NULL DEFAULT '{}'::jsonb,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at      TIMESTAMPTZ
);

CREATE INDEX ix_projects_org ON projects (organization_id);
CREATE UNIQUE INDEX ux_projects_org_name_active
    ON projects (organization_id, lower(name))
    WHERE deleted_at IS NULL;

CREATE TABLE agents (
    id                     UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name                   VARCHAR(255) NOT NULL,
    specialization         VARCHAR(100) NOT NULL,
    description            TEXT,
    total_executions       BIGINT       NOT NULL DEFAULT 0,
    successful_executions  BIGINT       NOT NULL DEFAULT 0,
    success_rate           DOUBLE PRECISION NOT NULL DEFAULT 0,
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at             TIMESTAMPTZ
);

CREATE UNIQUE INDEX ux_agents_name_active
    ON agents (lower(name))
    WHERE deleted_at IS NULL;

CREATE TABLE workflows (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID         REFERENCES organizations (id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    description     TEXT,
    -- Ordered list of step definitions, e.g.
    -- [{"order":1,"name":"analyze project"}, ...].
    steps           JSONB        NOT NULL DEFAULT '[]'::jsonb,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at      TIMESTAMPTZ
);

CREATE INDEX ix_workflows_org ON workflows (organization_id);
