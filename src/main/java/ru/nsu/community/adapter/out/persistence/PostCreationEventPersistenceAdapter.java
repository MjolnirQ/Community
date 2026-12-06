package ru.nsu.community.adapter.out.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.out.persistence.entity.PostCreationEventEntity;
import ru.nsu.community.adapter.out.persistence.repository.PostCreationEventJpaRepository;
import ru.nsu.community.application.port.out.store.PostCreationEventStore;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PostCreationEventPersistenceAdapter implements PostCreationEventStore {
    private final PostCreationEventJpaRepository jpaRepository;

    @Override
    public long countByAuthorIdAndCreatedAtAfter(UUID authorId, Instant since) {
        return jpaRepository.countByAuthorIdAndCreatedAtAfter(authorId, since);
    }

    @Override
    public void lockByAuthorId(UUID authorId) {
        jpaRepository.lockByAuthorId(authorId);
    }

    @Override
    public void save(UUID authorId, Instant createdAt) {
        jpaRepository.save(PostCreationEventEntity.builder()
                .authorId(authorId)
                .createdAt(createdAt)
                .build());
    }
}
