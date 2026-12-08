package ru.nsu.community.application.port.out.store;

import ru.nsu.community.application.port.out.PostPreview;
import ru.nsu.community.domain.model.Post;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PostStore {
    Optional<PostPreview> findPreviewById(UUID postId);

    List<String> findImageObjectKeysByCommunityId(UUID communityId);

    List<PostPreview> findPostPreviewsByCommunityId(
            UUID communityId,
            Instant snapshotTime,
            Instant afterCreatedAt,
            UUID afterId,
            int fetchSize
    );

    Post save(Post post);

    void delete(UUID postId);

    void saveImage(UUID postId, String objectKey);
}
