package ru.nsu.community.application.port.in;

import ru.nsu.community.domain.model.PostingPolicy;

public record CreateCommunityCommand(String name, PostingPolicy postingPolicy, String rules) {}
