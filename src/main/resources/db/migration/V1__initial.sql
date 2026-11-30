CREATE TABLE communities (
    id UUID PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    owner_id UUID NOT NULL,
    posting_policy VARCHAR(255) NOT NULL
                         CONSTRAINT communities_posting_policy_check
                         CHECK ( posting_policy in ('ALL_MEMBERS', 'OWNER_ONLY') ),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE memberships (
    id UUID PRIMARY KEY,
    community_id UUID NOT NULL REFERENCES communities(id) ON DELETE CASCADE,
    user_id UUID NOT NULL,
    role VARCHAR(255) NOT NULL
        CONSTRAINT memberships_role_check CHECK (role IN ('OWNER', 'MEMBER')),
    joined_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_membership_community_user UNIQUE (community_id, user_id)
);

CREATE TABLE posts (
    id UUID PRIMARY KEY,
    community_id UUID NOT NULL REFERENCES communities(id) ON DELETE CASCADE,
    author_id UUID NOT NULL,
    text TEXT,
    catalog_object_id VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_posts_community_id ON posts (community_id);

CREATE TABLE comments (
    id UUID PRIMARY KEY,
    post_id UUID NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
    author_id UUID NOT NULL,
    text VARCHAR(2000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_comments_post_id ON comments (post_id);

CREATE TABLE post_images (
    post_id UUID PRIMARY KEY REFERENCES posts(id) ON DELETE CASCADE,
    object_key TEXT NOT NULL UNIQUE
);

