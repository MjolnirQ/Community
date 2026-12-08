package ru.nsu.community.adapter.out.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.out.persistence.entity.PostEntity;
import ru.nsu.community.adapter.out.persistence.entity.PostImageEntity;
import ru.nsu.community.adapter.out.persistence.repository.CommunityJpaRepository;
import ru.nsu.community.adapter.out.persistence.repository.PostImageJpaRepository;
import ru.nsu.community.adapter.out.persistence.repository.PostJpaRepository;
import ru.nsu.community.adapter.out.persistence.repository.PostPreviewRow;
import ru.nsu.community.application.port.out.PostPreview;
import ru.nsu.community.application.port.out.store.PostStore;
import ru.nsu.community.domain.model.Post;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PostPersistenceAdapter implements PostStore {
    private final PostJpaRepository postJpaRepository;
    private final CommunityJpaRepository communityJpaRepository;
    private final PostImageJpaRepository postImageJpaRepository;

    @Override
    public Optional<PostPreview> findPreviewById(UUID postId) {
        return postJpaRepository.findPreviewById(postId).map(this::toPreview);
    }

    @Override
    public List<String> findImageObjectKeysByCommunityId(UUID communityId) {
        return postJpaRepository.findImageObjectKeysByCommunityId(communityId);
    }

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

    @Override
    public Post save(Post post) {
        PostEntity entity = PostEntity.builder()
                .community(communityJpaRepository.getReferenceById(post.communityId()))
                .authorId(post.authorId())
                .text(post.text())
                .catalogObjectId(post.catalogObjectId())
                .createdAt(post.createdAt())
                .build();

        PostEntity saved = postJpaRepository.save(entity);

        return new Post(
                saved.getId(),
                saved.getCommunity().getId(),
                saved.getAuthorId(),
                saved.getText(),
                saved.getCatalogObjectId(),
                saved.getCreatedAt()
        );
    }

    @Override
    public void delete(UUID postId) {
        postJpaRepository.deleteById(postId);
    }

    @Override
    public void saveImage(UUID postId, String objectKey) {
        PostImageEntity entity = PostImageEntity.builder()
                .post(postJpaRepository.getReferenceById(postId))
                .objectKey(objectKey)
                .build();

        postImageJpaRepository.save(entity);
    }

    private PostPreview toPreview(PostPreviewRow row) {
        return new PostPreview(
                row.getId(), row.getCommunityId(), row.getAuthorId(), row.getText(),
                row.getImageObjectKey(), row.getCatalogObjectId(), row.getCreatedAt(), row.getCommentCount()
        );
    }
}
