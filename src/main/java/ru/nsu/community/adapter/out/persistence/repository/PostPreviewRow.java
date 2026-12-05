package ru.nsu.community.adapter.out.persistence.repository;

import java.time.Instant;
import java.util.UUID;

public interface PostPreviewRow {
    UUID getId();

    UUID getCommunityId();

    UUID getAuthorId();

    String getText();

    String getCatalogObjectId();

    Instant getCreatedAt();

    String getImageObjectKey();

    long getCommentCount();
}
