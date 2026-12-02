package ru.nsu.community.application.port.out;

import java.time.Instant;
import java.util.UUID;

public record PostPreview(
        UUID id,
        UUID communityId,
        UUID authorId,
        String text,
        String imageObjectKey,
        String catalogObjectId,
        Instant createdAt,
        long commentCount
) {}
