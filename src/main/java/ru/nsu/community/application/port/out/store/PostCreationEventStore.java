package ru.nsu.community.application.port.out.store;

import java.time.Instant;
import java.util.UUID;

public interface PostCreationEventStore {
    long countByAuthorIdAndCreatedAtAfter(UUID authorId, Instant since);

    void lockByAuthorId(UUID authorId);

    void save(UUID authorId, Instant createdAt);
}
