package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record FeedPage(
        List<PostResponse> items,
        @JsonProperty("next_cursor") String encodedNextCursor
) {}
