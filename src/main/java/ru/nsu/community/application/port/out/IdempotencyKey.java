package ru.nsu.community.application.port.out;

import ru.nsu.community.domain.model.Post;

import java.time.Instant;
import java.util.UUID;

public record IdempotencyKey(
        UUID userId,
        String key,
        String requestHash,
        Post post,
        Instant createdAt
) {}
