package ru.nsu.community.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import ru.nsu.community.application.port.in.*;
import ru.nsu.community.application.port.out.*;
import ru.nsu.community.application.port.out.store.*;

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
    private final ImageValidationPort imageValidationPort;
    private final S3StoragePort s3StoragePort;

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

        Set<UUID> authorIds = items.stream().map(PostPreview::authorId).collect(Collectors.toSet());
        Set<Integer> objectIds = items.stream()
                .map(PostPreview::catalogObjectId)
                .filter(Objects::nonNull)
                .map(Integer::valueOf)
                .collect(Collectors.toSet());
        Map<UUID, UserPreview> authors = userServicePort.getUserPreviews(authorIds);
        Map<Integer, CatalogObjectPreview> catalogObjects = catalogServicePort.resolveObjects(objectIds);
        return new FeedPageResult(items, nextCursor, authors, catalogObjects);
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

    @Override
    @Transactional
    public PostResult createPost(
            UUID communityId,
            UUID userId,
            String idempotencyKey,
            String text,
            MultipartFile image,
            String catalogObjectId
    ) {
        postCreationEventStore.lockByAuthorId(userId);

        Optional<IdempotencyKey> existingKey = keyStore.findByUserIdAndKey(userId, idempotencyKey);
        String requestHash = calculateRequestHash(communityId, text, catalogObjectId, image);

        if (existingKey.isPresent()) {
            IdempotencyKey saved = existingKey.get();

            if (!saved.requestHash().equals(requestHash)) {
                throw new PostCreationException(PostCreationException.Reason.IDEMPOTENCY_CONFLICT);
            }

            Post post = saved.post();
            PostPreview preview = postStore.findPreviewById(post.id()).orElseThrow(
                    () -> new IllegalStateException("Idempotency key references a missing post")
            );
            return toPostResult(post, preview.imageObjectKey(),
                    ensureGetObject(post.catalogObjectId()), preview.commentCount());
        }

        if ((text == null || text.isBlank()) && image == null) {
            throw new PostCreationException(PostCreationException.Reason.EMPTY_CONTENT);
        }

        String contentType = ensureCreatePost(communityId, userId, text, image);
        Map<Integer, CatalogObjectPreview> objectPreviewMap = ensureGetObject(catalogObjectId);

        String imageObjectKey = null;

        if (image != null) {
            imageObjectKey = "posts/" + UUID.randomUUID();

            try (InputStream inputStream = image.getInputStream()) {
                s3StoragePort.upload(imageObjectKey, inputStream, image.getSize(), contentType);
                deleteImageOnRollback(imageObjectKey);
            } catch (IOException exception) {
                throw new CommunityOperationException("Failed to read post image", exception);
            }
        }

        Instant createdAt  = Instant.now();
        Post savedPost = postStore.save(new Post(
                null,
                communityId,
                userId,
                text,
                catalogObjectId,
                createdAt
        ));

        if (imageObjectKey != null) {
            postStore.saveImage(savedPost.id(), imageObjectKey);
        }

        postCreationEventStore.save(userId, createdAt);

        keyStore.save(new IdempotencyKey(userId, idempotencyKey, requestHash, savedPost, createdAt));

        return toPostResult(savedPost, imageObjectKey, objectPreviewMap, 0);
    }

    private PostResult toPostResult(
            Post post, String imageObjectKey,
            Map<Integer, CatalogObjectPreview> catalogObjects, long commentCount
    ) {
        UserPreview author = userServicePort.getUserPreviews(Set.of(post.authorId())).get(post.authorId());
        CatalogObjectPreview catalogObject = post.catalogObjectId() == null
                ? null
                : catalogObjects.get(Integer.valueOf(post.catalogObjectId()));
        return new PostResult(post, author, imageObjectKey, catalogObject, commentCount);
    }

    private String ensureCreatePost(
            UUID communityId,
            UUID userId,
            String postText,
            MultipartFile image
    ) {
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

        if (image != null) {
            try (InputStream input = image.getInputStream()) {
                return imageValidationPort.validate(input, image.getSize());
            } catch (IOException exception) {
                throw new CommunityOperationException("Failed to read post image", exception);
            }
        }

        return null;
    }

    private Map<Integer, CatalogObjectPreview> ensureGetObject(String object) {
        if (object == null) {
            return Map.of();
        }
        int objectId;
        try {
            objectId = Integer.parseInt(object);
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

        return  catalogServiceResponse;
    }

    private void deleteImageOnRollback(String objectKey) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) {
                            s3StoragePort.delete(objectKey);
                        }
                    }
                }
        );
    }

    private String calculateRequestHash(
            UUID communityId,
            String text,
            String catalogObjectId,
            MultipartFile image
    ) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new CommunityOperationException("Failed to initialize request hashing", exception);
        }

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
        } catch (IOException exception) {
            throw new CommunityOperationException("Failed to calculate request hash", exception);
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
