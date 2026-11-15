package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ApiErrorResponse(
        ApiError error,
        @JsonProperty("request_id") String requestId
) {
    public static ApiErrorResponse of(String code, String message, String requestId) {
        return new ApiErrorResponse(new ApiError(code, message), requestId);
    }

    public record ApiError(String code, String message) {}
}
