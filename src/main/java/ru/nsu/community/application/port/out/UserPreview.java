package ru.nsu.community.application.port.out;

import java.util.UUID;

public record UserPreview(UUID id, String username, String avatarUrl) {
}
