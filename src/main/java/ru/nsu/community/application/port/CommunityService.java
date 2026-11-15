package ru.nsu.community.application.port;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.nsu.community.application.port.in.*;
import ru.nsu.community.application.port.out.CommunityPreview;
import ru.nsu.community.application.port.out.store.CommunityStore;
import ru.nsu.community.application.port.out.store.MembershipStore;
import ru.nsu.community.application.port.out.CommunityDetails;
import ru.nsu.community.domain.model.Community;
import ru.nsu.community.domain.model.Membership;
import ru.nsu.community.domain.model.MembershipRole;
import ru.nsu.community.domain.model.PostingPolicy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CommunityService implements CommunityManagementUseCase {
    private final CommunityStore communityStore;
    private final MembershipStore membershipStore;

    @Override
    @Transactional
    public Community createCommunity(UUID userId, CreateCommunityCommand command) {
        String name = command.name();
        String ownerId = userId.toString();
        communityStore.lockForCreation();

        if (communityStore.countByOwnerId(ownerId) >= 10) {
            throw new CommunityCreationException(CommunityCreationException.Reason.OWNER_LIMIT);
        }
        if (communityStore.existsByNameIgnoreCase(name)) {
            throw new CommunityCreationException(CommunityCreationException.Reason.NAME_TAKEN);
        }

        PostingPolicy policy = command.postingPolicy() == null
                ? PostingPolicy.ALL_MEMBERS
                : command.postingPolicy();

        Instant createdAt = Instant.now();
        Community community = communityStore.save(new Community(null, name, ownerId, policy, createdAt));
        membershipStore.save(new Membership(null, community.id(), ownerId, MembershipRole.OWNER, createdAt));
        return community;
    }

    @Override
    public CommunityPageResult getCommunities(String q, int limit, CommunityCursor cursor, String viewerId) {
        String afterName = cursor == null ? null : cursor.nameKey();
        UUID afterId = cursor == null ? null : cursor.id();

        List<CommunityPreview> items = communityStore.findPreviews(q, afterName, afterId, viewerId, limit + 1);
        CommunityCursor lastCursor = null;

        if (items.size() > limit) {
            items = items.subList(0, limit);
            CommunityPreview lastPreview = items.getLast();
            lastCursor = new CommunityCursor(lastPreview.nameKey(), lastPreview.id());
        }

        return new CommunityPageResult(items, lastCursor);
    }

    @Override
    public CommunityDetails getCommunity(UUID communityId, UUID userId) {
        String viewerId = userId == null ? null : userId.toString();
        return communityStore.findDetailsById(communityId, viewerId).orElseThrow(
                () -> new CommunityNotFoundException("Community not found")
        );
    }

    @Override
    @Transactional
    public boolean joinCommunity(UUID communityId, UUID userId) {
        Community community = ensureGetCommunity(communityId);

        return membershipStore.addMemberIfAbsent(communityId, userId.toString());
    }

    @Override
    @Transactional
    public void leaveCommunity(UUID communityId, UUID userId) {
        Community community = ensureGetCommunity(communityId);
        Membership membership = ensureGetMembership(userId, communityId);

        if (!membership.canLeave()) {
            throw new MemberCantLeaveCommunityException("Owner can't leave his community");
        }

        membershipStore.leaveCommunity(communityId, userId.toString());
    }

    @Override
    public void deleteCommunity(UUID userId, UUID communityId) {
    }

    private Community ensureGetCommunity(UUID communityId) {
        return communityStore.findById(communityId).orElseThrow(
                () -> new CommunityNotFoundException("Community not found")
        );
    }

    private Membership ensureGetMembership(UUID userId, UUID communityId) {
        return membershipStore.findMembership(communityId, userId).orElseThrow(
                () -> new MembershipNotFoundException("Membership not found")
        );
    }
}
