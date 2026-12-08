package ru.nsu.community.application.port.out.store;

import java.time.Instant;
import java.util.UUID;

public interface CommentCreationEventStore {
    void lockByAuthorId(UUID authorId);
    boolean existsByAuthorIdAndCreatedAtAfter(UUID authorId, Instant since);
    void save(UUID authorId, Instant createdAt);
}
