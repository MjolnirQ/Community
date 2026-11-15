package ru.nsu.community.domain.model;

import java.time.Instant;
import java.util.UUID;

public record Membership(
        UUID id,
        UUID communityId,
        String userId,
        MembershipRole role,
        Instant joinedAt
) {
    public boolean canLeave() {
        return role != MembershipRole.OWNER;
    }
}
