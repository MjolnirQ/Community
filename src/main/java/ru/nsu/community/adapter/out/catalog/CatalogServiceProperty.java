package ru.nsu.community.adapter.out.catalog;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "service.catalog-service")
public record CatalogServiceProperty(
        String url
) {}
