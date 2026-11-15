package ru.nsu.community.domain.model;

import java.util.UUID;

public record PostImage(
        UUID postId,
        String objectKey,
        String contentType,
        long sizeBytes
) {}
