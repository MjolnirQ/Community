package ru.nsu.community.application.port.in;

import java.util.UUID;

public record CommunityCursor(
        String nameKey,
        UUID id
) implements Cursor {}
