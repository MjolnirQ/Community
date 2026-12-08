package ru.nsu.community.adapter.out.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.out.persistence.entity.CommentEntity;
import ru.nsu.community.adapter.out.persistence.repository.CommentJpaRepository;
import ru.nsu.community.adapter.out.persistence.repository.PostJpaRepository;
import ru.nsu.community.application.port.out.store.CommentStore;
import ru.nsu.community.domain.model.Comment;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CommentPersistenceAdapter implements CommentStore {
    private final CommentJpaRepository jpaRepository;
    private final PostJpaRepository postJpaRepository;

    @Override
    public List<Comment> findByPostId(UUID postId, Instant afterCreatedAt, UUID afterId, int fetchSize) {
        return jpaRepository.findPageByPostId(postId, afterCreatedAt, afterId, fetchSize)
                .stream().map(this::toDomain).toList();
    }

    @Override
    public Comment save(Comment comment) {
        CommentEntity entity = CommentEntity.builder()
                .post(postJpaRepository.getReferenceById(comment.postId()))
                .authorId(comment.authorId())
                .text(comment.text())
                .createdAt(comment.createdAt())
                .build();
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<Comment> findById(UUID commentId) {
        return jpaRepository.findById(commentId).map(this::toDomain);
    }

    @Override
    public void deleteById(UUID commentId) {
        jpaRepository.deleteById(commentId);
    }

    private Comment toDomain(CommentEntity entity) {
        return new Comment(entity.getId(), entity.getPost().getId(), entity.getAuthorId(),
                entity.getText(), entity.getCreatedAt());
    }
}
