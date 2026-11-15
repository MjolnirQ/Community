package ru.nsu.community.application.port.in;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import ru.nsu.community.application.port.out.CommunityDetails;
import ru.nsu.community.domain.model.Community;

import java.util.UUID;

public interface CommunityManagementUseCase {
    Community createCommunity(UUID userId, CreateCommunityCommand command);

    CommunityPageResult getCommunities(String q, int limit, CommunityCursor cursor, String viewerId);

    CommunityDetails getCommunity(UUID communityId, UUID userId);

    boolean joinCommunity(UUID communityId, UUID userId);

    void leaveCommunity(UUID communityId, UUID userId);

    void deleteCommunity(UUID userId, UUID communityId);
}
