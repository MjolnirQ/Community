package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.nsu.community.application.port.out.UserPreview;
import ru.nsu.community.domain.model.Post;

import java.time.Instant;
import java.util.UUID;

public record PostResponse(
        UUID id,
        @JsonProperty("community_id") UUID communityId,
        @JsonProperty("author_id") UUID authorId,
        PostPreviewResponse.AuthorResponse author,
        String text,
        @JsonProperty("image_url") String imageUrl,
        @JsonProperty("catalog_object") Object catalogObject,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("comment_count") long commentCount
) {
    public static PostResponse from(
            Post post, UserPreview author, String imageUrl, Object catalogObject, long commentCount
    ) {
        return new PostResponse(
                post.id(),
                post.communityId(),
                post.authorId(),
                author == null ? null : new PostPreviewResponse.AuthorResponse(
                        author.id(), author.username(), author.avatarUrl()
                ),
                post.text(),
                imageUrl,
                catalogObject,
                post.createdAt(),
                commentCount
        );
    }
}
