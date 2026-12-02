package ru.nsu.community.adapter.out.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

public record UserPreviewsResponse(
        List<Item> items,
        @JsonProperty("not_found_ids") List<UUID> notFoundIds
) {
    public record Item(UUID id, String username, @JsonProperty("avatar_url") String avatarUrl) {}
}
