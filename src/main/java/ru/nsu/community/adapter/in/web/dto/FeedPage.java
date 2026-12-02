package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.nsu.community.application.port.out.PostPreview;
import ru.nsu.community.application.port.out.UserPreview;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record FeedPage(
    List<PostPreviewResponse> items,

    @JsonProperty("next_cursor")
    String encodedNextCursor
) {
    public static FeedPage from(
            List<PostPreview> items, Map<UUID, UserPreview> authors, String encodedNextCursor
    ) {
        return new FeedPage(
                items.stream().map(post -> PostPreviewResponse.from(post, authors.get(post.authorId()))).toList(),
                encodedNextCursor
        );
    }
}
