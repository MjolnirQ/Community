package ru.nsu.community.application.port;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.nsu.community.application.port.in.*;
import ru.nsu.community.application.port.out.*;
import ru.nsu.community.application.port.out.store.CommunityStore;
import ru.nsu.community.application.port.out.store.IdempotencyKeyStore;
import ru.nsu.community.application.port.out.store.PostStore;
import ru.nsu.community.application.port.out.store.PostCreationEventStore;
import ru.nsu.community.application.port.out.store.MembershipStore;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import ru.nsu.community.domain.model.*;

import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommunityService implements CommunityManagementUseCase {
    private final CommunityStore communityStore;
    private final MembershipStore membershipStore;
    private final PostStore postStore;
    private final PostCreationEventStore postCreationEventStore;
    private final IdempotencyKeyStore keyStore;
    private final UserServicePort userServicePort;
    private final CatalogServicePort catalogServicePort;

    @Override
    @Transactional(readOnly = true)
    public FeedPageResult getCommunityPosts(UUID communityId, int limit, PostCursor cursor) {
        ensureGetCommunity(communityId);
        Instant snapshotTime = cursor == null ? Instant.now() : cursor.snapshotTime();
        Instant afterCreatedAt = cursor == null ? null : cursor.afterCreatedAt();
        UUID afterId = cursor == null ? null : cursor.afterId();

        List<PostPreview> items = postStore.findPostPreviewsByCommunityId(
                communityId, snapshotTime, afterCreatedAt, afterId, limit + 1
        );

        PostCursor nextCursor = null;
        if (items.size() > limit) {
            items = items.subList(0, limit);
            PostPreview last = items.getLast();
            nextCursor = new PostCursor(snapshotTime, last.createdAt(), last.id());
        }

        var authorIds = items.stream().map(PostPreview::authorId).collect(Collectors.toSet());
        return new FeedPageResult(items, nextCursor, userServicePort.getUserPreviews(authorIds));
    }

    @Override
    @Transactional
    public Community createCommunity(UUID userId, CreateCommunityCommand command) {
        String name = command.name();
        communityStore.lockForCreation();

        if (communityStore.countByOwnerId(userId) >= 10) {
            throw new CommunityCreationException(CommunityCreationException.Reason.OWNER_LIMIT);
        }
        if (communityStore.existsByNameIgnoreCase(name)) {
            throw new CommunityCreationException(CommunityCreationException.Reason.NAME_TAKEN);
        }

        PostingPolicy policy = command.postingPolicy() == null
                ? PostingPolicy.ALL_MEMBERS
                : command.postingPolicy();

        Instant createdAt = Instant.now();
        Community community = communityStore.save(new Community(null, name, userId, policy, createdAt));
        membershipStore.save(new Membership(null, community.id(), userId, MembershipRole.OWNER, createdAt));

        return community;
    }

    @Override
    @Transactional(readOnly = true)
    public CommunityPageResult getCommunities(String q, int limit, CommunityCursor cursor, UUID viewerId) {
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

    @Transactional
    @Override
    public CommunityPageResult getCommunitiesByMember(
            int limit, CommunityCursor cursor, UUID viewerId, UUID memberId, String accessToken
    ) {
        if (!userServicePort.canViewCommunities(memberId, accessToken)) {
            throw new UserCommunitiesAccessDeniedException("User communities are not available");
        }

        String afterName = cursor == null ? null : cursor.nameKey();
        UUID afterId = cursor == null ? null : cursor.id();

        List<CommunityPreview> items = communityStore.findCommunityPreviewsByMemberId(
                memberId, afterName, afterId, viewerId, limit + 1
        );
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
        return communityStore.findDetailsById(communityId, userId).orElseThrow(
                () -> new CommunityNotFoundException("Community not found")
        );
    }

    @Override
    @Transactional
    public boolean joinCommunity(UUID communityId, UUID userId) {
        Community community = ensureGetCommunity(communityId);

        return membershipStore.addMemberIfAbsent(communityId, userId);
    }

    @Override
    @Transactional
    public void leaveCommunity(UUID communityId, UUID userId) {
        ensureGetCommunity(communityId);
        Membership membership = ensureGetMembership(userId, communityId);

        if (!membership.canLeave()) {
            throw new MemberCantLeaveCommunityException("Owner can't leave his community");
        }

        membershipStore.leaveCommunity(communityId, userId);
    }

    @Override
    @Transactional
    public CommunityDetails editCommunity(UUID communityId, UUID userId, CommunityChanges changes) {
        if (changes.name() != null) {
            communityStore.lockForCreation();
        }
        CommunityDetails communityDetails = ensureGetCommunityDetails(communityId, userId);

        if (!communityDetails.ownerId().equals(userId)) {
            throw new CommunityOwnershipRequiredException("Community ownership required");
        }

        if (changes.name() != null
                && !changes.name().equalsIgnoreCase(communityDetails.name())
                && communityStore.existsByNameIgnoreCase(changes.name())) {
            throw new CommunityCreationException(CommunityCreationException.Reason.NAME_TAKEN);
        }

        communityStore.update(communityId, changes);

        return new CommunityDetails(
                communityDetails.id(),
                changes.name() == null ? communityDetails.name() : changes.name(),
                communityDetails.ownerId(),
                changes.postingPolicy() == null ? communityDetails.postingPolicy() : changes.postingPolicy(),
                communityDetails.memberCount(),
                communityDetails.myMembership()
        );
    }


    @Override
    public void deleteCommunity(UUID userId, UUID communityId) {
    }

    private CommunityDetails ensureGetCommunityDetails(UUID communityId, UUID userId) {
        return communityStore.findDetailsById(communityId, userId).orElseThrow(
                () -> new CommunityNotFoundException("Community not found")
        );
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

    @Transactional
    public Post createPost(
            UUID communityId,
            UUID userId,
            String idempotencyKey,
            String text,
            MultipartFile image,
            String catalogObjectId
    ) throws IOException, NoSuchAlgorithmException {
        Optional<IdempotencyKey> existingKey = keyStore.findByUserIdAndKey(userId, idempotencyKey);

        if (existingKey.isPresent()) {
            IdempotencyKey saved = existingKey.get();
            String requestHash = calculateRequestHash(communityId, text, catalogObjectId, image);

            if (!saved.requestHash().equals(requestHash)) {
                throw new PostCreationException(PostCreationException.Reason.IDEMPOTENCY_CONFLICT);
            }

            return saved.post();
        }

        if ((text == null || text.isBlank()) && (image == null || image.isEmpty())) {
            throw new PostCreationException(PostCreationException.Reason.EMPTY_CONTENT);
        }

        //TODO: проверка изображений и сохранение в S3

        return new Post(null, null, null, null, null, null);
    }

    private void ensureCreatePost(UUID communityId, UUID userId, String postText, String catalogObjectId) {
        Community community = ensureGetCommunity(communityId);
        Membership membership = membershipStore.findMembership(communityId, userId).orElseThrow(
                () -> new PostCreationException(PostCreationException.Reason.POSTING_FORBIDDEN)
        );

        if (community.postingPolicy().equals(PostingPolicy.OWNER_ONLY)
                && !membership.role().equals(MembershipRole.OWNER)) {
            throw new PostCreationException(PostCreationException.Reason.POSTING_FORBIDDEN);
        }

        if (postText != null && postText.codePointCount(0, postText.length()) > 10_000) {
            throw new PostCreationException(PostCreationException.Reason.TEXT_TOO_LONG);
        }

        Instant now = Instant.now();
        Instant since = now.minus(1, ChronoUnit.HOURS);

        if (postCreationEventStore.countByAuthorIdAndCreatedAtAfter(userId, since) >= 10) {
            throw new PostCreationLimitExceededException();
        }

        if (catalogObjectId != null) {
            Integer objectId;
            try {
                objectId = Integer.valueOf(catalogObjectId);
            } catch (NumberFormatException exception) {
                throw new PostCreationException(PostCreationException.Reason.INVALID_CATALOG_OBJECT_ID);
            }
            if (objectId < 1) {
                throw new PostCreationException(PostCreationException.Reason.INVALID_CATALOG_OBJECT_ID);
            }
            Map<Integer, CatalogObjectPreview> catalogServiceResponse =
                    catalogServicePort.resolveObjects(Set.of(objectId));
            if (!catalogServiceResponse.containsKey(objectId)) {
                throw new PostCreationException(PostCreationException.Reason.CATALOG_OBJECT_UNAVAILABLE);
            }
        }
    }

    private String calculateRequestHash(
            UUID communityId,
            String text,
            String catalogObjectId,
            MultipartFile image
    ) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        try (var output = new DataOutputStream(
                new DigestOutputStream(OutputStream.nullOutputStream(), digest)
        )) {
            writeHashField(output, communityId.toString());
            writeHashField(output, text);
            writeHashField(output, catalogObjectId);

            boolean hasImage = image != null && !image.isEmpty();
            output.writeBoolean(hasImage);

            if (hasImage) {
                output.writeLong(image.getSize());

                try (InputStream input = image.getInputStream()) {
                    input.transferTo(output);
                }
            }
        }

        return HexFormat.of().formatHex(digest.digest());
    }

    private void writeHashField(DataOutputStream output, String value)
            throws IOException {
        if (value == null) {
            output.writeInt(-1);
            return;
        }

        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        output.writeInt(bytes.length);
        output.write(bytes);
    }
}
