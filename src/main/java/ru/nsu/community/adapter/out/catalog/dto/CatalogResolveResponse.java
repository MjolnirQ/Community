package ru.nsu.community.adapter.out.catalog.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CatalogResolveResponse(
        List<Item> items,
        @JsonProperty("not_found_ids") List<Integer> notFoundIds
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            int id,
            String title,
            @JsonProperty("category_id") int categoryId,
            @JsonProperty("image_url") String imageUrl,
            @JsonProperty("rating_summary") RatingSummary ratingSummary,
            Capabilities capabilities
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RatingSummary(BigDecimal average, long count) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Capabilities(
            @JsonProperty("supports_status") boolean supportsStatus,
            @JsonProperty("allowed_statuses") List<String> allowedStatuses
    ) {}
}
