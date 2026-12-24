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
            WITH matched_communities AS (
                SELECT c.id, c.name, lower(c.name) AS name_key,
                       CASE
                           WHEN CAST(:query AS text) IS NULL THEN 0
                           WHEN lower(c.name) = CAST(:query AS text) THEN 0
                           WHEN lower(c.name) LIKE CAST(:prefixPattern AS text) ESCAPE '!' THEN 1
                           ELSE 2
                       END AS match_rank
                FROM communities c
                WHERE CAST(:pattern AS text) IS NULL
                   OR lower(c.name) LIKE CAST(:pattern AS text) ESCAPE '!'
            ), selected_communities AS (
                SELECT c.* FROM matched_communities c
                WHERE CAST(:afterId AS uuid) IS NULL OR
                      (c.match_rank, c.name_key, c.id) >
                      (CAST(:afterMatchRank AS integer), CAST(:afterName AS text), CAST(:afterId AS uuid))
                ORDER BY c.match_rank, c.name_key, c.id
                LIMIT :fetchSize
            )
            SELECT c.id, c.name, c.name_key AS "nameKey", c.match_rank AS "matchRank",
                   (SELECT count(*) FROM memberships m WHERE m.community_id = c.id) AS "memberCount",
                   viewer.role AS "myMembership"
            FROM selected_communities c
            LEFT JOIN memberships viewer ON viewer.community_id = c.id
                                        AND viewer.user_id = CAST(:viewerId AS uuid)
            ORDER BY c.match_rank, c.name_key, c.id
            """, nativeQuery = true)
    List<CommunityPreviewRow> findCommunityPreviews(
            @Param("query") String query,
            @Param("prefixPattern") String prefixPattern,
            @Param("pattern") String pattern,
            @Param("afterMatchRank") Integer afterMatchRank,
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
        SELECT c.id, c.name, c.name_key AS "nameKey", 0 AS "matchRank",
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
            SELECT c.id, c.name, c.owner_id AS "ownerId", c.posting_policy AS "postingPolicy", c.rules AS "rules",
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
        String getRules();

        long getMemberCount();

        String getMyMembership();
    }

    interface CommunityPreviewRow {
        UUID getId();

        String getName();

        String getNameKey();

        int getMatchRank();

        long getMemberCount();

        String getMyMembership();
    }
}
