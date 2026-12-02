package ru.nsu.community.application.port.in;

import java.util.UUID;

public interface FeedManagementUseCase {
    FeedPageResult getFeed(int limit, FeedCursor cursor, UUID viewerId, String accessToken);
}
