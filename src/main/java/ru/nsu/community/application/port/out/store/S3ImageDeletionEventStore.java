package ru.nsu.community.application.port.out.store;

import ru.nsu.community.application.port.out.S3ImageDeletionEvent;

import java.util.List;
import java.util.UUID;

public interface S3ImageDeletionEventStore {
    void save(String objectKey);

    List<S3ImageDeletionEvent> findBatch(int limit);

    void incrementAttempts(List<UUID> ids);

    void deleteAllById(List<UUID> ids);
}
