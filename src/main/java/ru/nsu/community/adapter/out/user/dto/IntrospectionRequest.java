package ru.nsu.community.adapter.out.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record IntrospectionRequest(@JsonProperty("access_token") String accessToken) {
}
