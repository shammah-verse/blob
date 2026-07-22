-- Executions: a task carried out by an agent on a project.
--
-- Executions are immutable historical records (no soft-delete column): they
-- capture what an agent did, how long it took, how many tokens it used and
-- whether it succeeded, so the platform can learn from past work.

CREATE TABLE executions (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id   UUID         NOT NULL REFERENCES organizations (id) ON DELETE CASCADE,
    project_id        UUID         REFERENCES projects (id) ON DELETE SET NULL,
    agent_id          UUID         REFERENCES agents (id) ON DELETE SET NULL,
    capability_id     UUID         REFERENCES capabilities (id) ON DELETE SET NULL,
    task_description  TEXT         NOT NULL,
    status            VARCHAR(50)  NOT NULL DEFAULT 'PENDING',
    duration_ms       BIGINT,
    token_usage       BIGINT       NOT NULL DEFAULT 0,
    successful         BOOLEAN,
    output            TEXT,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX ix_executions_org ON executions (organization_id);
CREATE INDEX ix_executions_project ON executions (project_id);
CREATE INDEX ix_executions_agent ON executions (agent_id);
CREATE INDEX ix_executions_status ON executions (organization_id, status);
