package ru.nsu.community.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.nsu.community.adapter.out.persistence.entity.PostCreationEventEntity;

import java.time.Instant;
import java.util.UUID;

public interface PostCreationEventJpaRepository extends JpaRepository<PostCreationEventEntity, UUID> {
    long countByAuthorIdAndCreatedAtAfter(UUID authorId, Instant since);
}
