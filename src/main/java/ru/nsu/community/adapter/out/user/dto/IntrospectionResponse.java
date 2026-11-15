package ru.nsu.community.adapter.out.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record IntrospectionResponse(
        boolean active,
        @JsonProperty("user_id") UUID userId
) {}
