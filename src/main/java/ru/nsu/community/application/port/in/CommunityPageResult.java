package ru.nsu.community.application.port.in;

import ru.nsu.community.application.port.out.CommunityPreview;

import java.util.List;

public record CommunityPageResult(
        List<CommunityPreview> items,
        CommunityCursor nextCursor
) {}
