package ru.nsu.community.application.port.out;

import java.math.BigDecimal;
import java.util.List;

public record CatalogObjectPreview(
        int id,
        String title,
        int categoryId,
        String imageUrl,
        RatingSummary ratingSummary,
        Capabilities capabilities
) {
    public record RatingSummary(BigDecimal average, long count) {}

    public record Capabilities(boolean supportsStatus, List<String> allowedStatuses) {}
}
