package ru.nsu.community.application.port.in;

import java.time.Instant;
import java.util.UUID;

public record FeedCursor(
        Instant snapshotTime,
        Instant afterCreatedAt,
        UUID afterId
) implements Cursor {}
