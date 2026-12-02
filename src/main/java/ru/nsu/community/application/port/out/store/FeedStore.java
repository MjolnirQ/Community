package ru.nsu.community.application.port.out.store;

import ru.nsu.community.application.port.out.PostPreview;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface FeedStore {
    List<PostPreview> findPreviews(
            UUID viewerId,
            Set<UUID> blockedAuthorIds,
            Instant snapshotTime,
            Instant afterCreatedAt,
            UUID afterId,
            int fetchSize
    );
}
