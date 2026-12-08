package ru.nsu.community.application.port.in;

import java.time.Instant;
import java.util.UUID;

public record CommentCursor(Instant afterCreatedAt, UUID afterId) implements Cursor {}
