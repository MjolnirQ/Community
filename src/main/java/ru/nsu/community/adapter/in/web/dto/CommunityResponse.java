package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.nsu.community.application.port.out.CommunityDetails;
import ru.nsu.community.domain.model.Community;

import java.util.Locale;

import java.util.UUID;

public record CommunityResponse(
        UUID id,
        String name,
        @JsonProperty("owner_id") UUID ownerId,
        String visibility,
        @JsonProperty("posting_policy") String postingPolicy,
        String rules,
        @JsonProperty("member_count") int memberCount,
        @JsonProperty("my_membership") String myMembership
) {
    public static CommunityResponse forCreatedCommunity(Community community) {
        return new CommunityResponse(
                community.id(),
                community.name(),
                community.ownerId(),
                "public",
                community.postingPolicy().name().toLowerCase(Locale.ROOT),
                community.rules(),
                1,
                "owner"
        );
    }

    public static CommunityResponse from(CommunityDetails community) {
        return new CommunityResponse(
                community.id(),
                community.name(),
                community.ownerId(),
                "public",
                community.postingPolicy().name().toLowerCase(Locale.ROOT),
                community.rules(),
                Math.toIntExact(community.memberCount()),
                community.myMembership() == null ? null : community.myMembership().name().toLowerCase(Locale.ROOT)
        );
    }
}
