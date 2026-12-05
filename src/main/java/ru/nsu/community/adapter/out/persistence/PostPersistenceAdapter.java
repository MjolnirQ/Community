package ru.nsu.community.adapter.out.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.out.persistence.repository.PostJpaRepository;
import ru.nsu.community.adapter.out.persistence.repository.PostPreviewRow;
import ru.nsu.community.application.port.out.PostPreview;
import ru.nsu.community.application.port.out.store.PostStore;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PostPersistenceAdapter implements PostStore {
    private final PostJpaRepository postJpaRepository;

    @Override
    public List<PostPreview> findPostPreviewsByCommunityId(
            UUID communityId,
            Instant snapshotTime,
            Instant afterCreatedAt,
            UUID afterId,
            int fetchSize
    ) {
        return postJpaRepository.findPostPreviewsByCommunityId(
                communityId, snapshotTime, afterCreatedAt, afterId, fetchSize
        ).stream().map(this::toPreview).toList();
    }

    private PostPreview toPreview(PostPreviewRow row) {
        return new PostPreview(
                row.getId(), row.getCommunityId(), row.getAuthorId(), row.getText(),
                row.getImageObjectKey(), row.getCatalogObjectId(), row.getCreatedAt(), row.getCommentCount()
        );
    }
}
