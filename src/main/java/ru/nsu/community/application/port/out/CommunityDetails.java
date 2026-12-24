package ru.nsu.community.application.port.out;

import lombok.Setter;
import ru.nsu.community.domain.model.MembershipRole;
import ru.nsu.community.domain.model.PostingPolicy;

import java.util.UUID;

public record CommunityDetails(
        UUID id,
        String name,
        UUID ownerId,
        PostingPolicy postingPolicy,
        String rules,
        long memberCount,
        MembershipRole myMembership
) {}
