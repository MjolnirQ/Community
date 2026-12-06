CREATE TABLE post_creation_events (
    id UUID PRIMARY KEY,
    author_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_post_creation_events_author_created_at
    ON post_creation_events (author_id, created_at);

CREATE TABLE post_creation_requests (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    idempotency_key VARCHAR(255) NOT NULL,
    request_hash VARCHAR(255) NOT NULL,
    post_id UUID NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_post_creation_user_key UNIQUE (user_id, idempotency_key)
);

CREATE INDEX idx_post_creation_requests_post_id
    ON post_creation_requests (post_id);
