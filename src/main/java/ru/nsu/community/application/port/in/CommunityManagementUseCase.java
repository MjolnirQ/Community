package ru.nsu.community.application.port.in;

import org.springframework.web.multipart.MultipartFile;
import ru.nsu.community.application.port.out.CommunityChanges;
import ru.nsu.community.application.port.out.CommunityDetails;
import ru.nsu.community.domain.model.Community;

import java.util.UUID;

public interface CommunityManagementUseCase {
    FeedPageResult getCommunityPosts(UUID communityId, int limit, PostCursor cursor);

    PostResult getPost(UUID postId);

    PostResult createPost(
            UUID communityId,
            UUID userId,
            String idempotencyKey,
            String text,
            MultipartFile image,
            String catalogObjectId
    );

    void deletePost(UUID postId, UUID userId);

    Community createCommunity(UUID userId, CreateCommunityCommand command);

    CommunityPageResult getCommunities(String q, int limit, CommunityCursor cursor, UUID viewerId);

    CommunityPageResult getCommunitiesByMember(int limit, CommunityCursor cursor, UUID viewerId, UUID memberId, String accessToken);

    CommunityDetails getCommunity(UUID communityId, UUID userId);

    boolean joinCommunity(UUID communityId, UUID userId);

    void leaveCommunity(UUID communityId, UUID userId);

    CommunityDetails editCommunity(UUID communityId, UUID userId, CommunityChanges changes);

    void deleteCommunity(UUID userId, UUID communityId);
}
