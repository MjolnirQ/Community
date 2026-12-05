package ru.nsu.community.adapter.out.catalog;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(CatalogServiceProperty.class)
public class CatalogServiceConfig {
    private final CatalogServiceProperty properties;

    public CatalogServiceConfig(CatalogServiceProperty properties) {
        this.properties = properties;
    }

    @Bean
    public RestClient catalogServiceRestClient(@Value("${service.community.token}") String serviceToken) {
        return RestClient.builder()
                .baseUrl(properties.url())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeaders(httpHeaders -> httpHeaders.setBearerAuth(serviceToken))
                .build();
    }
}
