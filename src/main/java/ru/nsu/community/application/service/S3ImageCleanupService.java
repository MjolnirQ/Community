package ru.nsu.community.application.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.nsu.community.application.port.out.S3ImageDeletionEvent;
import ru.nsu.community.application.port.out.store.S3ImageDeletionEventStore;
import ru.nsu.community.application.port.out.store.S3StoragePort;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class S3ImageCleanupService {
    private static final int BATCH_SIZE = 1000;

    private final S3ImageDeletionEventStore eventStore;
    private final S3StoragePort s3StoragePort;

    @Scheduled(fixedDelayString = "${s3.cleanup.interval}")
    @Transactional
    public void cleanup() {
        List<S3ImageDeletionEvent> tasks = eventStore.findBatch(BATCH_SIZE);
        if (tasks.isEmpty()) {
            return;
        }

        Set<String> notDeleted = s3StoragePort.deleteAll(tasks.stream().map(S3ImageDeletionEvent::objectKey).toList());
        List<UUID> failedIds = new ArrayList<>();
        List<UUID> successfulIds = new ArrayList<>();

        for (S3ImageDeletionEvent task : tasks) {
            if (notDeleted.contains(task.objectKey())) {
                failedIds.add(task.id());
            } else {
                successfulIds.add(task.id());
            }
        }

        if (!failedIds.isEmpty()) {
            eventStore.incrementAttempts(failedIds);
        }
        if (!successfulIds.isEmpty()) {
            eventStore.deleteAllById(successfulIds);
        }

    }
}
