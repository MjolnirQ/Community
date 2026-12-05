package ru.nsu.community.application.port;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.nsu.community.application.port.in.*;
import ru.nsu.community.application.port.out.PostPreview;
import ru.nsu.community.application.port.out.UserServicePort;
import ru.nsu.community.application.port.out.UserPreview;
import ru.nsu.community.application.port.out.store.FeedStore;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
public class FeedService implements FeedManagementUseCase {
    private final FeedStore feedStore;
    private final UserServicePort userServicePort;

    @Override
    public FeedPageResult getFeed(int limit, PostCursor cursor, UUID viewerId, String accessToken) {
        Instant snapshotTime = cursor == null ? Instant.now() : cursor.snapshotTime();
        Instant afterCreatedAt = cursor == null ? null : cursor.afterCreatedAt();
        UUID afterId = cursor == null ? null : cursor.afterId();

        Set<UUID> blockedUsers = viewerId == null ? Set.of() : userServicePort.getBlockedUserIds(viewerId, accessToken);

        List<PostPreview> items = feedStore.findPreviews(viewerId, blockedUsers, snapshotTime, afterCreatedAt, afterId, limit + 1);

        PostCursor lastCursor = null;
        if (items.size() > limit) {
            items = items.subList(0, limit);
            PostPreview lastPreview = items.getLast();
            lastCursor = new PostCursor(snapshotTime, lastPreview.createdAt(), lastPreview.id());
        }

        Set<UUID> authorIds = items.stream().map(PostPreview::authorId).collect(Collectors.toSet());
        Map<UUID, UserPreview> authors = userServicePort.getUserPreviews(authorIds);
        return new FeedPageResult(items, lastCursor, authors);
    }
}
