package ru.nsu.community.application;

import org.junit.jupiter.api.Test;
import ru.nsu.community.application.port.in.PostCursor;
import ru.nsu.community.application.port.out.PostPreview;
import ru.nsu.community.application.port.out.UserPreview;
import ru.nsu.community.application.port.out.UserServicePort;
import ru.nsu.community.application.port.out.CatalogServicePort;
import ru.nsu.community.application.port.out.store.S3StoragePort;
import ru.nsu.community.adapter.in.web.PostResponseMapper;
import ru.nsu.community.adapter.in.web.cursor.PostCursorCodec;
import ru.nsu.community.application.port.out.store.FeedStore;
import ru.nsu.community.application.service.FeedService;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class FeedAuthorsTest {
    @Test
    void enrichesOnlyReturnedPostsWithOneUniqueAuthorBatch() {
        var store = mock(FeedStore.class);
        var users = mock(UserServicePort.class);
        var catalog = mock(CatalogServicePort.class);
        var service = new FeedService(store, users, catalog);
        UUID sharedAuthor = UUID.randomUUID();
        UUID extraAuthor = UUID.randomUUID();
        var first = post(sharedAuthor);
        var second = post(sharedAuthor);
        var extra = post(extraAuthor);
        var cursor = new PostCursor(Instant.now(), Instant.now(), UUID.randomUUID());
        when(store.findPreviews(null, Set.of(), cursor.snapshotTime(),
                cursor.afterCreatedAt(), cursor.afterId(), 3)).thenReturn(List.of(first, second, extra));
        when(users.getUserPreviews(Set.of(sharedAuthor)))
                .thenReturn(Map.of(sharedAuthor, new UserPreview(sharedAuthor, "reader", null)));

        var result = service.getFeed(2, cursor, null, null);
        assertEquals(List.of(first, second), result.items());
        verify(users).getUserPreviews(Set.of(sharedAuthor));
        verifyNoMoreInteractions(users);
        var response = new PostResponseMapper(mock(S3StoragePort.class), mock(PostCursorCodec.class))
                .toFeedPage(result);
        assertEquals("reader", response.items().get(0).author().username());
        assertEquals("reader", response.items().get(1).author().username());
        var json = new ObjectMapper().readTree(new ObjectMapper().writeValueAsBytes(response));
        assertTrue(json.get("items").get(0).get("author").get("avatar_url").isNull());
    }

    @Test
    void emptyPageUsesEmptyAuthorBatch() {
        var store = mock(FeedStore.class);
        var users = mock(UserServicePort.class);
        when(store.findPreviews(isNull(), eq(Set.of()), any(Instant.class), isNull(), isNull(), eq(21)))
                .thenReturn(List.of());
        var page = new FeedService(store, users, mock(CatalogServicePort.class)).getFeed(20, null, null, null);
        assertTrue(page.authors().isEmpty());
        verify(users).getUserPreviews(Set.of());
        verifyNoMoreInteractions(users);
    }

    private PostPreview post(UUID author) {
        return new PostPreview(UUID.randomUUID(), UUID.randomUUID(), author,
                "Text", null, null, Instant.now(), 0);
    }
}
