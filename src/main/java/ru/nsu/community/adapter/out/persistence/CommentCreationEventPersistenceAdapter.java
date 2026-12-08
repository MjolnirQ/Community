package ru.nsu.community.adapter.out.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.out.persistence.entity.CommentCreationEventEntity;
import ru.nsu.community.adapter.out.persistence.repository.CommentCreationEventJpaRepository;
import ru.nsu.community.application.port.out.store.CommentCreationEventStore;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CommentCreationEventPersistenceAdapter implements CommentCreationEventStore {
    private final CommentCreationEventJpaRepository jpaRepository;

    @Override
    public void lockByAuthorId(UUID authorId) {
        jpaRepository.lockByAuthorId(authorId);
    }

    @Override
    public boolean existsByAuthorIdAndCreatedAtAfter(UUID authorId, Instant since) {
        return jpaRepository.existsByAuthorIdAndCreatedAtAfter(authorId, since);
    }

    @Override
    public void save(UUID authorId, Instant createdAt) {
        jpaRepository.save(CommentCreationEventEntity.builder()
                .authorId(authorId)
                .createdAt(createdAt)
                .build());
    }
}
