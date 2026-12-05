package ru.nsu.community.adapter.out.user;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@ConfigurationProperties(prefix = "service.user-service")
public record UserServiceProperties(
        String url
) {}
