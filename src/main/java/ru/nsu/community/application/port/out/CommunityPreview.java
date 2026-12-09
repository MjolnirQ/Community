package ru.nsu.community.application.port.out;

import ru.nsu.community.domain.model.MembershipRole;

import java.util.UUID;

public record CommunityPreview(
        UUID id,
        String name,
        String nameKey,
        int matchRank,
        long memberCount,
        MembershipRole myMembership
) {}
