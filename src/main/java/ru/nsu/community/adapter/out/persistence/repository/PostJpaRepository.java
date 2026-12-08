package ru.nsu.community.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.nsu.community.adapter.out.persistence.entity.PostEntity;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PostJpaRepository extends JpaRepository<PostEntity, UUID> {
    @Query(value = """
            SELECT image.object_key
            FROM post_images image
            JOIN posts p ON p.id = image.post_id
            WHERE p.community_id = :communityId
            """, nativeQuery = true)
    List<String> findImageObjectKeysByCommunityId(@Param("communityId") UUID communityId);

    @Query(value = """
            SELECT p.id, p.community_id AS "communityId", p.author_id AS "authorId",
                   p.text, p.catalog_object_id AS "catalogObjectId",
                   p.created_at AS "createdAt", image.object_key AS "imageObjectKey",
                   (SELECT count(*) FROM comments c WHERE c.post_id = p.id) AS "commentCount"
            FROM posts p
            LEFT JOIN post_images image ON image.post_id = p.id
            WHERE p.id = :postId
            """, nativeQuery = true)
    Optional<PostPreviewRow> findPreviewById(@Param("postId") UUID postId);

    @Query(value = """
            WITH selected_posts AS (
                SELECT p.id, p.community_id, p.author_id, p.text,
                       p.catalog_object_id, p.created_at
                FROM posts p
                WHERE p.community_id = :communityId
                  AND p.created_at <= CAST(:snapshotTime AS timestamptz)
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
    List<PostPreviewRow> findPostPreviewsByCommunityId(
            @Param("communityId") UUID communityId,
            @Param("snapshotTime") Instant snapshotTime,
            @Param("afterCreatedAt") Instant afterCreatedAt,
            @Param("afterId") UUID afterId,
            @Param("fetchSize") int fetchSize
    );

}
