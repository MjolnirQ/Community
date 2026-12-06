package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record PostResponse(
        UUID id,
        @JsonProperty("community_id") UUID communityId,
        @JsonProperty("author_id") UUID authorId,
        AuthorResponse author,
        String text,
        @JsonProperty("image_url") String imageUrl,
        @JsonProperty("catalog_object") CatalogObjectResponse catalogObject,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("comment_count") long commentCount
) {
    public record AuthorResponse(
            UUID id,
            String username,
            @JsonProperty("avatar_url") String avatarUrl
    ) {}
}
