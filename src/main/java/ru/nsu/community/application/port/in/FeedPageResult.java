package ru.nsu.community.application.port.in;

import ru.nsu.community.application.port.out.PostPreview;
import ru.nsu.community.application.port.out.CatalogObjectPreview;
import ru.nsu.community.application.port.out.UserPreview;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record FeedPageResult(
        List<PostPreview> items,
        PostCursor nextCursor,
        Map<UUID, UserPreview> authors,
        Map<Integer, CatalogObjectPreview> catalogObjects
) {}
