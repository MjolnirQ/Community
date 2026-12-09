CREATE TABLE s3_image_deletion_event (
    id UUID PRIMARY KEY,
    object_key VARCHAR(255) NOT NULL UNIQUE,
    attempts INTEGER NOT NULL DEFAULT 0
);
