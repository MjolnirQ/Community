package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.nsu.community.application.port.out.CommunityPreview;

import java.util.Locale;
import java.util.UUID;

public record CommunityPreviewResponse(
        UUID id,
        String name,
        @JsonProperty(value = "image_url")
        String imageUrl,
        @JsonProperty(value = "member_count")
        int memberCount,
        String visibility,
        @JsonProperty(value = "my_membership")
        String myMembership
) {
    public static CommunityPreviewResponse from(CommunityPreview preview) {
        String role = preview.myMembership() == null
                ? null
                : preview.myMembership().name().toLowerCase(Locale.ROOT);
        return new CommunityPreviewResponse(
                preview.id(), preview.name(), null, Math.toIntExact(preview.memberCount()), "public", role
        );
    }
}
