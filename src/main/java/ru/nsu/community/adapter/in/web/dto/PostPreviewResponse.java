package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.nsu.community.application.port.out.PostPreview;
import ru.nsu.community.application.port.out.UserPreview;

import java.time.Instant;
import java.util.UUID;

public record PostPreviewResponse(
        UUID id,
        @JsonProperty("community_id") UUID communityId,
        @JsonProperty("author_id") UUID authorId,
        AuthorResponse author,
        String text,
        @JsonProperty("image_url") String imageUrl,
        @JsonProperty("catalog_object") Object catalogObject,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("comment_count") long commentCount
) {
    private static final int TEXT_LIMIT = 300;
    private static final String ELLIPSIS = "...";

    public static PostPreviewResponse from(PostPreview post, UserPreview author) {
        return new PostPreviewResponse(
                post.id(),
                post.communityId(),
                post.authorId(),
                author == null ? null : new AuthorResponse(author.id(), author.username(), author.avatarUrl()),
                shortenText(post.text()),
                null,
                null,
                post.createdAt(),
                post.commentCount()
        );
    }

    private static String shortenText(String text) {
        if (text == null || text.codePointCount(0, text.length()) <= TEXT_LIMIT) {
            return text;
        }
        int end = text.offsetByCodePoints(0, TEXT_LIMIT - ELLIPSIS.length());
        return text.substring(0, end) + ELLIPSIS;
    }

    public record AuthorResponse(
            UUID id,
            String username,
            @JsonProperty("avatar_url") String avatarUrl
    ) {}
}
