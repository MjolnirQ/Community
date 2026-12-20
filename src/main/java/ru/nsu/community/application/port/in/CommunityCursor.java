package ru.nsu.community.application.port.in;

import java.util.UUID;

public record CommunityCursor(
        Integer matchRank,
        String nameKey,
        UUID afterId
) implements Cursor {}
