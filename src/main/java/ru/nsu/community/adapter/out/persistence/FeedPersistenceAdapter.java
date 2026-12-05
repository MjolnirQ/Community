package ru.nsu.community.adapter.out.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.out.persistence.repository.FeedJpaRepository;
import ru.nsu.community.adapter.out.persistence.repository.PostPreviewRow;
import ru.nsu.community.application.port.out.PostPreview;
import ru.nsu.community.application.port.out.store.FeedStore;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class FeedPersistenceAdapter implements FeedStore {
    private final FeedJpaRepository feedJpaRepository;

    @Override
    public List<PostPreview> findPreviews(
            UUID viewerId,
            Set<UUID> blockedAuthorIds,
            Instant snapshotTime,
            Instant afterCreatedAt,
            UUID afterId,
            int fetchSize
    ) {
        return feedJpaRepository.findPreviews(
                viewerId,
                blockedAuthorIds.toArray(UUID[]::new),
                snapshotTime,
                afterCreatedAt,
                afterId,
                fetchSize
        ).stream().map(this::toPreview).toList();
    }

    private PostPreview toPreview(PostPreviewRow row) {
        return new PostPreview(
                row.getId(),
                row.getCommunityId(),
                row.getAuthorId(),
                row.getText(),
                row.getImageObjectKey(),
                row.getCatalogObjectId(),
                row.getCreatedAt(),
                row.getCommentCount()
        );
    }
}
