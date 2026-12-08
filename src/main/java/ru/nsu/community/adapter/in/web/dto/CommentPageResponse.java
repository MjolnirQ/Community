package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.nsu.community.domain.model.Comment;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CommentPageResponse(
        List<Item> items,
        @JsonProperty("next_cursor") String encodedNextCursor
) {
    public static CommentPageResponse from(List<Comment> items, String encodedNextCursor) {
        return new CommentPageResponse(items.stream().map(Item::from).toList(), encodedNextCursor);
    }

    public record Item(
            UUID id,
            @JsonProperty("post_id") UUID postId,
            @JsonProperty("author_id") UUID authorId,
            String text,
            @JsonProperty("created_at") Instant createdAt
    ) {
        private static Item from(Comment comment) {
            return new Item(comment.id(), comment.postId(), comment.authorId(),
                    comment.text(), comment.createdAt());
        }
    }
}
