package ru.nsu.community.application.support;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.locks.ReentrantLock;

@Component
public class S3OrphanCleanupFilesWriter {
    private final ReentrantLock lock = new ReentrantLock();

    private final String orphanFilesPath;

    public S3OrphanCleanupFilesWriter(@Value("${s3.orphan-cleanup.directory}") String orphanFilesPath) {
        this.orphanFilesPath = orphanFilesPath;
    }

    public void append(String objectKey) {
        lock.lock();

        try {
            Files.writeString(
                    Path.of(orphanFilesPath, "keys.txt"),
                    objectKey + "\n",
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (IOException exception) {
            throw new UncheckedIOException(
                    "Failed to append orphan image key: " + objectKey,
                    exception
            );
        } finally {
            lock.unlock();
        }
    }
}
