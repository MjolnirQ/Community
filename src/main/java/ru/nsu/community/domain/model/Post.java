package ru.nsu.community.domain.model;

import java.time.Instant;
import java.util.UUID;

public record Post(
        UUID id,
        UUID communityId,
        String authorId,
        String text,
        String catalogObjectId,
        Instant createdAt)
{}
