package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.nsu.community.domain.model.Comment;

import java.time.Instant;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        @JsonProperty("post_id") UUID postId,
        @JsonProperty("author_id") UUID authorId,
        String text,
        @JsonProperty("created_at") Instant createdAt
) {
    public static CommentResponse from(Comment comment) {
        return new CommentResponse(
                comment.id(),
                comment.postId(),
                comment.authorId(),
                comment.text(),
                comment.createdAt()
        );
    }
}
