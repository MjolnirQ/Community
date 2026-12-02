package ru.nsu.community.adapter.out.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

public record BlockedUserIdsResponse(
        List<UUID> items,
        @JsonProperty("next_cursor") String nextCursor
) {}
