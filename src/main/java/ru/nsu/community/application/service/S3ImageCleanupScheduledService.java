package ru.nsu.community.application.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.nsu.community.adapter.out.s3.ImageStorageException;
import ru.nsu.community.application.port.out.S3ImageDeletionEvent;
import ru.nsu.community.application.port.out.store.S3ImageDeletionEventStore;
import ru.nsu.community.application.port.out.store.S3StoragePort;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class S3ImageCleanupScheduledService {
    private static final int BATCH_SIZE = 1000;

    private final S3ImageDeletionEventStore eventStore;
    private final S3StoragePort s3StoragePort;

    @Value("${s3.orphan-cleanup.directory}")
    private String orphanFilesPath;

    @Scheduled(fixedDelayString = "${s3.cleanup.interval}")
    @Transactional
    public void cleanupFromDatabase() {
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

    @Scheduled(fixedDelayString = "${s3.orphan-cleanup.interval}")
    public void cleanupFromFile() {
        long cursor;
        try {
            String currentCursor = Files.readString(Path.of(orphanFilesPath + "/cursor.txt"));
            cursor = Long.parseLong(currentCursor.strip());
        } catch (IOException exception) {
            log.error("Failed to read cursor in cursor.txt", exception);
            return;
        }

        String objectKey;
        long nextPos;

        try(RandomAccessFile file = new RandomAccessFile(
                Path.of(orphanFilesPath + "/keys.txt").toFile(), "r")
        ) {
            file.seek(cursor);
            objectKey = readCompletedLine(file);

            if (objectKey == null) {
                return;
            }

            nextPos = file.getFilePointer();

        } catch (IOException exception) {
            log.error("Failed to read orphan cleanup key", exception);
            return;
        }

        try {
            s3StoragePort.delete(objectKey);
        } catch (ImageStorageException exception) {
            log.error("Failed to delete orphan image. object_key={}", objectKey, exception);
            return;
        }

        try {
            saveCursorAtomic(nextPos);
        } catch (IOException exception) {
            log.error("Failed to update cursor in cursor.txt. next_pos={}", nextPos, exception);
        }
    }

    private String readCompletedLine(RandomAccessFile file) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        int value;
        while ((value = file.read()) != -1) {
            if (value == '\n') {
                if (buffer.size() > 0) {
                    return buffer.toString();
                }

                continue;
            }

            buffer.write(value);
        }

        return null;
    }

    private void saveCursorAtomic(long position) throws IOException {
        Path cursorPath = Path.of(orphanFilesPath, "cursor.txt");
        Path temporaryPath = Path.of(orphanFilesPath, "cursor.txt.tmp");

        Files.writeString(
                temporaryPath,
                Long.toString(position),
                StandardCharsets.UTF_8
        );

        Files.move(
                temporaryPath,
                cursorPath,
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
        );
    }
}
