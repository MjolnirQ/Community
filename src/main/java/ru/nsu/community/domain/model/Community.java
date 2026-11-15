package ru.nsu.community.domain.model;

import java.time.Instant;
import java.util.UUID;

public record Community(
        UUID id,
        String name,
        String ownerId,
        PostingPolicy postingPolicy,
        Instant createdAt
) {
    public boolean canPublish(String userId, boolean member) {
        return member && (postingPolicy == PostingPolicy.ALL_MEMBERS || ownerId.equals(userId));
    }
}
