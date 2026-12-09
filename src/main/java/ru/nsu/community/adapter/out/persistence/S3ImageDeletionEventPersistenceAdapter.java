package ru.nsu.community.adapter.out.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.out.persistence.entity.S3ImageDeletionEventEntity;
import ru.nsu.community.adapter.out.persistence.repository.S3ImageDeletionEventJpaRepository;
import ru.nsu.community.application.port.out.S3ImageDeletionEvent;
import ru.nsu.community.application.port.out.store.S3ImageDeletionEventStore;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class S3ImageDeletionEventPersistenceAdapter implements S3ImageDeletionEventStore {
    private final S3ImageDeletionEventJpaRepository jpaRepository;

    @Override
    public void save(String objectKey) {
        jpaRepository.save(S3ImageDeletionEventEntity.builder()
                .objectKey(objectKey)
                .build());
    }

    @Override
    public List<S3ImageDeletionEvent> findBatch(int limit) {
        return jpaRepository.findBatch(limit)
                .stream().map(this::toEvent).toList();
    }

    @Override
    public void incrementAttempts(List<UUID> ids) {
        jpaRepository.incrementAttempts(ids);
    }

    @Override
    public void deleteAllById(List<UUID> ids) {
        jpaRepository.deleteAllByIdInBatch(ids);
    }

    private S3ImageDeletionEvent toEvent(S3ImageDeletionEventEntity entity) {
        return new S3ImageDeletionEvent(entity.getId(), entity.getObjectKey(), entity.getAttempts());
    }
}
