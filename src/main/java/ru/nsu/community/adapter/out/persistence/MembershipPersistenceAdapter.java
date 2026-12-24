package ru.nsu.community.adapter.out.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.out.persistence.entity.MembershipEntity;
import ru.nsu.community.adapter.out.persistence.repository.CommunityJpaRepository;
import ru.nsu.community.adapter.out.persistence.repository.MembershipJpaRepository;
import ru.nsu.community.application.port.out.store.MembershipStore;
import ru.nsu.community.domain.model.Membership;
import ru.nsu.community.domain.model.MembershipRole;

import java.time.Instant;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class MembershipPersistenceAdapter implements MembershipStore {
    private final MembershipJpaRepository membershipRepository;
    private final CommunityJpaRepository communityRepository;

    @Override
    public void save(Membership membership) {
        membershipRepository.save(MembershipEntity.builder()
                .id(membership.id())
                .community(communityRepository.getReferenceById(membership.communityId()))
                .userId(membership.userId())
                .role(membership.role())
                .joinedAt(membership.joinedAt())
                .build());
    }

    @Override
    public boolean addMemberIfAbsent(
            UUID communityId,
            UUID userId
    ) {
        UUID id = UUID.randomUUID();
        Instant joinedAt = Instant.now();

        int res = membershipRepository.insertMemberIfAbsent(id, communityId, userId, joinedAt);
        // при конфликте (членство уже существует) можно возвращать joined: "false"
        // return res == 1 ? true : false

        return true;
    }

    @Override
    public void leaveCommunity(UUID communityId, UUID userId) {
        membershipRepository.deleteByCommunity_IdAndUserId(communityId, userId);
    }

    @Override
    public Optional<Membership> findMembership(UUID communityId, UUID userId) {
        return membershipRepository.findMembership(communityId, userId).map(this::toDomain);
    }

    @Override
    public List<Membership> findByCommunityId(UUID communityId) {
        return membershipRepository.findByCommunity_IdOrderByJoinedAtAsc(communityId).stream()
                .map(e -> new Membership(e.getId(), e.getCommunity().getId(), e.getUserId(), e.getRole(), e.getJoinedAt()))
                .toList();
    }

    private Membership toDomain(MembershipJpaRepository.MembershipRow row) {
        return new Membership(
                row.getId(),
                row.getCommunityId(),
                row.getUserId(),
                MembershipRole.valueOf(row.getRole()),
                row.getJoinedAt()
        );
    }
}
