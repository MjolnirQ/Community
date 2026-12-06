package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record CatalogObjectResponse(
        int id,
        String title,
        @JsonProperty("category_id") int categoryId,
        @JsonProperty("image_url") String imageUrl,
        @JsonProperty("rating_summary") RatingSummary ratingSummary
) {
    public record RatingSummary(
            BigDecimal average,
            long count
    ) {}
}