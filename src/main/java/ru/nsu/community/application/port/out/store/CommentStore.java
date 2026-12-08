package ru.nsu.community.application.port.out.store;

import ru.nsu.community.domain.model.Comment;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommentStore {
    Comment save(Comment comment);

    Optional<Comment> findById(UUID commentId);

    void deleteById(UUID commentId);

    List<Comment> findByPostId(UUID postId, Instant afterCreatedAt, UUID afterId, int fetchSize);
}
