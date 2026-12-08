package ru.nsu.community.application.port.in;

import ru.nsu.community.domain.model.Comment;

import java.util.UUID;

public interface CommentManagementUseCase {
    CommentPageResult getComments(UUID postId, int limit, CommentCursor cursor);

    Comment createComment(UUID postId, UUID authorId, String text);

    void deleteComment(UUID commentId, UUID userId);
}
