package ru.nsu.community.application.port.out.store;

import ru.nsu.community.domain.model.Membership;

import java.util.Optional;
import java.util.UUID;

public interface MembershipStore {
    void save(Membership membership);
    boolean addMemberIfAbsent(UUID communityId, String userId);

    void leaveCommunity(UUID communityId, String userId);

    Optional<Membership> findMembership(UUID communityId, UUID userId);
}
