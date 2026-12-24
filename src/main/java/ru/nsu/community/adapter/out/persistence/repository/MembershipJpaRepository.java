package ru.nsu.community.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.nsu.community.adapter.out.persistence.entity.MembershipEntity;

import java.time.Instant;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface MembershipJpaRepository extends JpaRepository<MembershipEntity, UUID> {
    List<MembershipEntity> findByCommunity_IdOrderByJoinedAtAsc(UUID communityId);
    @Modifying
    @Query(value = """
            INSERT INTO memberships (id, community_id, user_id, role, joined_at)
            VALUES (:id, :communityId, :userId, 'MEMBER', :joinedAt)
            ON CONFLICT (community_id, user_id) DO NOTHING
            """, nativeQuery = true)
    int insertMemberIfAbsent(
            @Param("id") UUID id,
            @Param("communityId") UUID communityId,
            @Param("userId") UUID userId,
            @Param("joinedAt") Instant joinedAt
    );

    void deleteByCommunity_IdAndUserId(UUID communityId, UUID userId);

    @Query(value = """
            SELECT m.id, m.community_id AS "communityId", m.user_id AS "userId",
                   m.role, m.joined_at AS "joinedAt"
            FROM memberships m
            WHERE m.community_id = :communityId AND m.user_id = :userId
            """, nativeQuery = true)
    Optional<MembershipRow> findMembership(
            @Param("communityId") UUID communityId,
            @Param("userId") UUID userId
    );

    interface MembershipRow {
        UUID getId();

        UUID getCommunityId();

        UUID getUserId();

        String getRole();

        Instant getJoinedAt();
    }
}
