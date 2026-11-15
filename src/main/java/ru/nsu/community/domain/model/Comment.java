package ru.nsu.community.domain.model;

import java.time.Instant;
import java.util.UUID;

public record Comment(
        UUID id,
        UUID postId,
        String authorId,
        String text,
        Instant createdAt
) {}
