package ru.nsu.community.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.nsu.community.adapter.out.persistence.entity.PostEntity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface FeedJpaRepository extends JpaRepository<PostEntity, UUID> {
    @Query(value = """
            WITH selected_posts AS (
                SELECT p.id, p.community_id, p.author_id, p.text,
                       p.catalog_object_id, p.created_at
                FROM posts p
                WHERE p.created_at <= CAST(:snapshotTime AS timestamptz)
                  AND (CAST(:viewerId AS uuid) IS NULL OR EXISTS (
                      SELECT 1 FROM memberships m
                      WHERE m.community_id = p.community_id
                        AND m.user_id = CAST(:viewerId AS uuid)
                  ))
                  AND NOT (p.author_id = ANY(CAST(:blockedAuthorIds AS uuid[])))
                  AND (CAST(:afterId AS uuid) IS NULL OR
                       (p.created_at, p.id) <
                       (CAST(:afterCreatedAt AS timestamptz), CAST(:afterId AS uuid)))
                ORDER BY p.created_at DESC, p.id DESC
                LIMIT :fetchSize
            )
            SELECT p.id, p.community_id AS "communityId", p.author_id AS "authorId",
                   p.text, p.catalog_object_id AS "catalogObjectId",
                   p.created_at AS "createdAt", image.object_key AS "imageObjectKey",
                   (SELECT count(*) FROM comments c WHERE c.post_id = p.id) AS "commentCount"
            FROM selected_posts p
            LEFT JOIN post_images image ON image.post_id = p.id
            ORDER BY p.created_at DESC, p.id DESC
            """, nativeQuery = true)
    List<PostPreviewRow> findPreviews(
            @Param("viewerId") UUID viewerId,
            @Param("blockedAuthorIds") UUID[] blockedAuthorIds,
            @Param("snapshotTime") Instant snapshotTime,
            @Param("afterCreatedAt") Instant afterCreatedAt,
            @Param("afterId") UUID afterId,
            @Param("fetchSize") int fetchSize
    );

    interface PostPreviewRow {
        UUID getId();

        UUID getCommunityId();

        UUID getAuthorId();

        String getText();

        String getCatalogObjectId();

        Instant getCreatedAt();

        String getImageObjectKey();

        long getCommentCount();
    }
}
