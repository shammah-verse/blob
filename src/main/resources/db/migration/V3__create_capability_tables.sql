-- Capability tables: the core intellectual property of Blob AI.
--
-- A capability is proven, reusable intelligence scoped to an organization.
-- capability_versions records its evolution over time, and
-- capability_usage_history records each reuse so metrics stay auditable.

CREATE TABLE capabilities (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id   UUID         NOT NULL REFERENCES organizations (id) ON DELETE CASCADE,
    workflow_id       UUID         REFERENCES workflows (id) ON DELETE SET NULL,
    name              VARCHAR(255) NOT NULL,
    -- Normalized, lower-cased, punctuation-stripped form of the name used as the
    -- first-line deduplication key. Maintained by the application layer.
    normalized_name   VARCHAR(255) NOT NULL,
    description       TEXT,
    category          VARCHAR(100) NOT NULL,
    success_rate      DOUBLE PRECISION NOT NULL DEFAULT 0,
    usage_count       BIGINT       NOT NULL DEFAULT 0,
    token_savings     BIGINT       NOT NULL DEFAULT 0,
    current_version   INTEGER      NOT NULL DEFAULT 1,
    -- Reserved for future vector-search integration; no embedding is computed yet.
    embedding_metadata JSONB       NOT NULL DEFAULT '{}'::jsonb,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at        TIMESTAMPTZ
);

CREATE INDEX ix_capabilities_org ON capabilities (organization_id);
CREATE INDEX ix_capabilities_category ON capabilities (organization_id, category);

-- Database backstop for deduplication: within a tenant an active capability
-- name (normalized) must be unique. The service layer performs richer
-- similarity checks; this constraint guarantees correctness under races.
CREATE UNIQUE INDEX ux_capabilities_org_normalized_name_active
    ON capabilities (organization_id, normalized_name)
    WHERE deleted_at IS NULL;

CREATE TABLE capability_versions (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    capability_id  UUID         NOT NULL REFERENCES capabilities (id) ON DELETE CASCADE,
    version         INTEGER     NOT NULL,
    description     TEXT,
    change_summary  TEXT,
    success_rate    DOUBLE PRECISION NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ux_capability_versions UNIQUE (capability_id, version)
);

CREATE INDEX ix_capability_versions_capability ON capability_versions (capability_id);

CREATE TABLE capability_usage_history (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    capability_id  UUID         NOT NULL REFERENCES capabilities (id) ON DELETE CASCADE,
    project_id     UUID         REFERENCES projects (id) ON DELETE SET NULL,
    -- Whether reusing the capability succeeded in this instance.
    successful      BOOLEAN     NOT NULL DEFAULT true,
    tokens_saved    BIGINT      NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_capability_usage_capability ON capability_usage_history (capability_id);
CREATE INDEX ix_capability_usage_project ON capability_usage_history (project_id);
