-- Stores pre-computed embeddings for capabilities to enable vector-based
-- similarity search. Uses a standard PostgreSQL FLOAT[] column so the
-- migration applies without the pgvector extension; a future migration can
-- add a pgvector `vector` column and index once the extension is available.
-- This table is only populated when blobai.features.vector-similarity.enabled=true.

CREATE TABLE capability_embeddings (
    id             UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    capability_id  UUID          NOT NULL REFERENCES capabilities (id) ON DELETE CASCADE,
    -- Serialized embedding vector; length matches the configured provider dimensions.
    embedding      FLOAT[]       NOT NULL,
    -- Identifies the model/provider that produced this embedding so stale
    -- entries can be detected and refreshed when the provider changes.
    model_id       VARCHAR(255)  NOT NULL DEFAULT 'stub',
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- One embedding per capability (re-embed on meaningful description change).
CREATE UNIQUE INDEX ux_capability_embeddings_capability ON capability_embeddings (capability_id);
