package ru.nsu.community.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.nsu.community.adapter.out.persistence.entity.CommentEntity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CommentJpaRepository extends JpaRepository<CommentEntity, UUID> {
    @Query(value = """
            SELECT c.* FROM comments c
            WHERE c.post_id = :postId
              AND (CAST(:afterId AS uuid) IS NULL OR
                   (c.created_at, c.id) <
                   (CAST(:afterCreatedAt AS timestamptz), CAST(:afterId AS uuid)))
            ORDER BY c.created_at DESC, c.id DESC
            LIMIT :fetchSize
            """, nativeQuery = true)
    List<CommentEntity> findPageByPostId(
            @Param("postId") UUID postId,
            @Param("afterCreatedAt") Instant afterCreatedAt,
            @Param("afterId") UUID afterId,
            @Param("fetchSize") int fetchSize
    );
}
