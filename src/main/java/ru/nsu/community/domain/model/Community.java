package ru.nsu.community.domain.model;

import java.time.Instant;
import java.util.UUID;

public record Community(
        UUID id,
        String name,
        UUID ownerId,
        PostingPolicy postingPolicy,
        String rules,
        Instant createdAt
) {
    public boolean canPublish(UUID userId, boolean member) {
        return member && (postingPolicy == PostingPolicy.ALL_MEMBERS || ownerId.equals(userId));
    }
}
