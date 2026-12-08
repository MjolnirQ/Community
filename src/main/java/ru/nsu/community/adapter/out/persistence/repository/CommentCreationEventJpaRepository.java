package ru.nsu.community.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.nsu.community.adapter.out.persistence.entity.CommentCreationEventEntity;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface CommentCreationEventJpaRepository extends JpaRepository<CommentCreationEventEntity, UUID> {
    boolean existsByAuthorIdAndCreatedAtAfter(UUID authorId, Instant since);

    @Query(value = """
        SELECT 1
        FROM pg_advisory_xact_lock(
            hashtextextended('comment_creation:' || CAST(:authorId AS text), 0)
        )
        """, nativeQuery = true)
    int lockByAuthorId(@Param("authorId") UUID authorId);
}
