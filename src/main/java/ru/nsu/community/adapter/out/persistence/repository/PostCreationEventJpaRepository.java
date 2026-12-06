package ru.nsu.community.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.nsu.community.adapter.out.persistence.entity.PostCreationEventEntity;

import java.time.Instant;
import java.util.UUID;

public interface PostCreationEventJpaRepository extends JpaRepository<PostCreationEventEntity, UUID> {
    long countByAuthorIdAndCreatedAtAfter(UUID authorId, Instant since);

    @Query(value = """
        SELECT 1
        FROM pg_advisory_xact_lock(
            hashtextextended('post_creation:' || CAST(:authorId AS text), 0)
        )
        """, nativeQuery = true)
    int lockByAuthorId(@Param("authorId") UUID authorId);
}
