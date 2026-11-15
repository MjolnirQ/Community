package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.nsu.community.application.port.out.CommunityPreview;

import java.util.List;

public record CommunityPage(
        List<CommunityPreviewResponse> items,

        @JsonProperty("next_cursor")
        String encodedNextCursor
) {
    public static CommunityPage from(List<CommunityPreview> items, String encodedNextCursor) {
        return new CommunityPage(items.stream().map(CommunityPreviewResponse::from).toList(), encodedNextCursor);
    }
}
