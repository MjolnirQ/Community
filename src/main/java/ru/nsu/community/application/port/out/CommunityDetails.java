package ru.nsu.community.application.port.out;

import ru.nsu.community.domain.model.MembershipRole;
import ru.nsu.community.domain.model.PostingPolicy;

import java.util.UUID;

public record CommunityDetails(
        UUID id,
        String name,
        String ownerId,
        PostingPolicy postingPolicy,
        long memberCount,
        MembershipRole myMembership
) {}
