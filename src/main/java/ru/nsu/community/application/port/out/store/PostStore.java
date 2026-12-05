package ru.nsu.community.application.port.out.store;

import ru.nsu.community.application.port.out.PostPreview;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PostStore {
    List<PostPreview> findPostPreviewsByCommunityId(
            UUID communityId,
            Instant snapshotTime,
            Instant afterCreatedAt,
            UUID afterId,
            int fetchSize
    );

}
