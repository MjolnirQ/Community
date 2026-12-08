CREATE TABLE comment_creation_events (
    id UUID PRIMARY KEY,
    author_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_comment_creation_events_author_created_at
    ON comment_creation_events (author_id, created_at);
