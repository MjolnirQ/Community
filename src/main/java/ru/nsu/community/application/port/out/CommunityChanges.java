package ru.nsu.community.application.port.out;

import ru.nsu.community.domain.model.PostingPolicy;

public record CommunityChanges(
        String name,
        PostingPolicy postingPolicy,
        String rules
) {}
