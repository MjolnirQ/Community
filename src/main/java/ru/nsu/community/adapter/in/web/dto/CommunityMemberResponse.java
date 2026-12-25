package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.nsu.community.domain.model.Membership;

import java.time.Instant;
import java.util.UUID;

public record CommunityMemberResponse(@JsonProperty("user_id") UUID userId, String role,
                                      @JsonProperty("joined_at") Instant joinedAt) {
    public static CommunityMemberResponse from(Membership m) {
        return new CommunityMemberResponse(m.userId(), m.role().name().toLowerCase(), m.joinedAt());
    }
}
