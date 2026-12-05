package ru.nsu.community.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.nsu.community.adapter.out.persistence.entity.CommunityEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CommunityJpaRepository extends JpaRepository<CommunityEntity, UUID> {
    @Modifying
    @Query(value = "LOCK TABLE communities IN SHARE ROW EXCLUSIVE MODE", nativeQuery = true)
    void lockForCreation();

    long countByOwnerId(UUID ownerId);

    boolean existsByNameIgnoreCase(String name);

    @Query(value = """
            WITH selected_communities AS (
                SELECT c.id, c.name, lower(c.name) AS name_key
                FROM communities c
                WHERE (CAST(:pattern AS text) IS NULL OR lower(c.name) LIKE CAST(:pattern AS text) ESCAPE '!')
                  AND (CAST(:afterId AS uuid) IS NULL OR
                       (lower(c.name), c.id) > (CAST(:afterName AS text), CAST(:afterId AS uuid)))
                ORDER BY name_key, c.id
                LIMIT :fetchSize
            )
            SELECT c.id, c.name, c.name_key AS "nameKey",
                   (SELECT count(*) FROM memberships m WHERE m.community_id = c.id) AS "memberCount",
                   viewer.role AS "myMembership"
            FROM selected_communities c
            LEFT JOIN memberships viewer ON viewer.community_id = c.id
                                        AND viewer.user_id = CAST(:viewerId AS uuid)
            ORDER BY c.name_key, c.id
            """, nativeQuery = true)
    List<CommunityPreviewRow> findCommunityPreviews(
            @Param("pattern") String pattern,
            @Param("afterName") String afterName,
            @Param("afterId") UUID afterId,
            @Param("viewerId") UUID viewerId,
            @Param("fetchSize") int fetchSize
    );

    @Query(value = """
        WITH selected_communities AS (
            SELECT c.id, c.name, lower(c.name) AS name_key
            FROM communities c
            WHERE EXISTS (
                SELECT 1
                FROM memberships membership
                WHERE membership.community_id = c.id
                  AND membership.user_id = :memberId
            )
              AND (CAST(:afterId AS uuid) IS NULL OR
                   (lower(c.name), c.id) >
                   (CAST(:afterName AS text), CAST(:afterId AS uuid)))
            ORDER BY name_key, c.id
            LIMIT :fetchSize
        )
        SELECT c.id, c.name, c.name_key AS "nameKey",
               (SELECT count(*) FROM memberships m WHERE m.community_id = c.id) AS "memberCount",
               viewer.role AS "myMembership"
        FROM selected_communities c
        LEFT JOIN memberships viewer ON viewer.community_id = c.id
                                    AND viewer.user_id = CAST(:viewerId AS uuid)
        ORDER BY c.name_key, c.id
        """, nativeQuery = true)
    List<CommunityPreviewRow> findCommunityPreviewsByMemberId(
            @Param("memberId") UUID memberId,
            @Param("afterName") String afterName,
            @Param("afterId") UUID afterId,
            @Param("viewerId") UUID viewerId,
            @Param("fetchSize") int fetchSize
    );

    @Query(value = """
            SELECT c.id, c.name, c.owner_id AS "ownerId", c.posting_policy AS "postingPolicy",
                   (SELECT count(*) FROM memberships m WHERE m.community_id = c.id) AS "memberCount",
                   viewer.role AS "myMembership"
            FROM communities c
            LEFT JOIN memberships viewer ON viewer.community_id = c.id
                                        AND viewer.user_id = CAST(:viewerId AS uuid)
            WHERE c.id = :communityId
            """, nativeQuery = true)
    Optional<CommunityDetailsRow> findDetailsById(
            @Param("communityId") UUID communityId,
            @Param("viewerId") UUID viewerId
    );

    interface CommunityDetailsRow {
        UUID getId();

        String getName();

        UUID getOwnerId();

        String getPostingPolicy();

        long getMemberCount();

        String getMyMembership();
    }

    interface CommunityPreviewRow {
        UUID getId();

        String getName();

        String getNameKey();

        long getMemberCount();

        String getMyMembership();
    }
}
