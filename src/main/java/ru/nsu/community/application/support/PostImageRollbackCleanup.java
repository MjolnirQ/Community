package ru.nsu.community.application.support;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import ru.nsu.community.adapter.out.s3.ImageStorageException;
import ru.nsu.community.application.port.out.store.S3ImageDeletionEventStore;
import ru.nsu.community.application.port.out.store.S3StoragePort;

import java.io.UncheckedIOException;

@Component
@Slf4j
@RequiredArgsConstructor
public class PostImageRollbackCleanup {
    private final PlatformTransactionManager transactionManager;
    private final S3OrphanCleanupFilesWriter cleanupFilesWriter;
    private final S3StoragePort s3StoragePort;
    private final S3ImageDeletionEventStore s3ImageDeletionEventStore;

    public void scheduleOnRollback(String objectKey) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) {
                            try {
                                template.executeWithoutResult(transactionStatus ->
                                        s3ImageDeletionEventStore.save(objectKey)
                                );
                            } catch (CannotCreateTransactionException | DataAccessResourceFailureException dbException) {
                                log.warn(
                                        "Failed to save image deletion task; attempting direct S3 deletion. object_key={}",
                                        objectKey,
                                        dbException
                                );
                                try {
                                    s3StoragePort.delete(objectKey);
                                } catch (ImageStorageException storageException) {
                                    log.error(
                                            "Image cleanup failed: task was not saved and direct S3 deletion failed. object_key={}",
                                            objectKey,
                                            storageException
                                    );

                                    registerOrphanImage(objectKey);
                                }
                            }
                        }
                    }
                }
        );
    }

    private void registerOrphanImage(String objectKey) {
        try {
            cleanupFilesWriter.append(objectKey);
        } catch (UncheckedIOException exception) {
            log.error(
                    "Failed to register orphan image for cleanup. object_key={}",
                    objectKey,
                    exception
            );
        }
    }
}
