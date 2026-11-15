package ru.nsu.community.adapter.out.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(UserServiceProperties.class)
public class UserServiceConfig {
    private final UserServiceProperties properties;

    public UserServiceConfig(UserServiceProperties properties) {
        this.properties = properties;
    }

    @Bean
    public RestClient userServiceRestClient(@Value("${service.community.token}") String serviceToken) {
        return RestClient.builder()
                .baseUrl(properties.url())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeaders(httpHeaders -> httpHeaders.setBearerAuth(serviceToken))
                .build();
    }
}
