-- Refresh tokens for stateless JWT session continuity.
--
-- Access tokens remain short-lived, self-contained JWTs. Long-lived refresh
-- tokens are opaque, high-entropy random strings that are NEVER stored in the
-- clear: only their SHA-256 hash is persisted, so a database disclosure cannot
-- be used to mint access tokens. Tokens are single-use and rotated on refresh
-- (the presented token is revoked as its successor is issued); logout revokes
-- them explicitly. Revoked/expired rows are retained for audit rather than
-- immediately deleted.

CREATE TABLE refresh_tokens (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    -- SHA-256 hex digest of the opaque token; unique so a presented token
    -- resolves to at most one row.
    token_hash  VARCHAR(64)  NOT NULL,
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked_at  TIMESTAMPTZ,
    -- Set when this token is rotated, pointing at the successor it was
    -- exchanged for. Enables reuse-detection and audit of a token chain.
    replaced_by UUID         REFERENCES refresh_tokens (id) ON DELETE SET NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_refresh_tokens_hash ON refresh_tokens (token_hash);
CREATE INDEX ix_refresh_tokens_user ON refresh_tokens (user_id);
