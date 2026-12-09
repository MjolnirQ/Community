package ru.nsu.community.application.port.out;

import java.util.UUID;

public record S3ImageDeletionEvent(
        UUID id,
        String objectKey,
        int attempts
) {}
