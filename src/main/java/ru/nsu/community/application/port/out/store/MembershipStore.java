package ru.nsu.community.application.port.out.store;

import ru.nsu.community.domain.model.Membership;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface MembershipStore {
    void save(Membership membership);
    boolean addMemberIfAbsent(UUID communityId, UUID userId);

    void leaveCommunity(UUID communityId, UUID userId);

    Optional<Membership> findMembership(UUID communityId, UUID userId);
    List<Membership> findByCommunityId(UUID communityId);
}
