package ru.nsu.community.adapter.out.catalog;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import ru.nsu.community.adapter.out.catalog.dto.CatalogResolveResponse;
import ru.nsu.community.application.port.out.CatalogObjectPreview;
import ru.nsu.community.application.port.out.CatalogServicePort;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CatalogServiceClient implements CatalogServicePort {
    private final RestClient catalogServiceRestClient;

    public CatalogServiceClient(@Qualifier("catalogServiceRestClient") RestClient catalogServiceRestClient) {
        this.catalogServiceRestClient = catalogServiceRestClient;
    }

    @Override
    public Map<Integer, CatalogObjectPreview> resolveObjects(Set<Integer> objectIds) {
        if (objectIds.isEmpty()) {
            return Map.of();
        }
        CatalogResolveResponse response = catalogServiceRestClient.post()
                .uri("/internal/catalog/objects/resolve")
                .body(Map.of("object_ids", objectIds))
                .retrieve()
                .body(CatalogResolveResponse.class);
        if (response == null || response.items() == null) {
            throw new RestClientException("Catalog Service returned an invalid resolve response");
        }
        return response.items().stream().collect(Collectors.toMap(
                CatalogResolveResponse.Item::id,
                this::toPreview
        ));
    }

    private CatalogObjectPreview toPreview(CatalogResolveResponse.Item item) {
        var rating = item.ratingSummary();
        var capabilities = item.capabilities();
        return new CatalogObjectPreview(
                item.id(),
                item.title(),
                item.categoryId(),
                item.imageUrl(),
                rating == null ? null : new CatalogObjectPreview.RatingSummary(rating.average(), rating.count()),
                capabilities == null ? null : new CatalogObjectPreview.Capabilities(
                        capabilities.supportsStatus(), capabilities.allowedStatuses()
                )
        );
    }
}
