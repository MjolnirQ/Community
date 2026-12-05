package ru.nsu.community.adapter.out.user.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

public record UserAccessCheckRequest(
        @JsonProperty("access_token")
        @JsonInclude(JsonInclude.Include.NON_NULL)
        String accessToken,
        List<Check> checks
) {
    public record Check(
            @JsonProperty("owner_id") UUID ownerId,
            String section
    ) {}
}
