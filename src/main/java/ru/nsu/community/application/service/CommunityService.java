package ru.nsu.community.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import ru.nsu.community.adapter.out.s3.ImageStorageException;
import ru.nsu.community.application.port.in.*;
import ru.nsu.community.application.port.out.*;
import ru.nsu.community.application.port.out.store.*;
import ru.nsu.community.application.support.PostRequestHasher;

import java.io.IOException;
import java.io.InputStream;

import ru.nsu.community.application.support.S3OrphanCleanupFilesWriter;
import ru.nsu.community.domain.model.*;

import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommunityService implements CommunityManagementUseCase {
    private static final int MAX_OWNED_COMMUNITIES = 10;
    private static final int MAX_POSTS_PER_HOUR = 10;
    private static final int MAX_POST_TEXT_LENGTH = 10_000;

    private final CommunityStore communityStore;
    private final MembershipStore membershipStore;
    private final PostStore postStore;
    private final PostCreationEventStore postCreationEventStore;
    private final IdempotencyKeyStore keyStore;
    private final UserServicePort userServicePort;
    private final CatalogServicePort catalogServicePort;
    private final ImageValidationPort imageValidationPort;
    private final S3StoragePort s3StoragePort;
    private final PostRequestHasher postRequestHasher;
    private final S3ImageDeletionEventStore s3ImageDeletionEventStore;

    private final PlatformTransactionManager transactionManager;
    private final S3OrphanCleanupFilesWriter cleanupFilesWriter;

    @Override
    @Transactional
    public Community createCommunity(UUID userId, CreateCommunityCommand command) {
        String name = command.name();
        communityStore.lockForCreation();

        if (communityStore.countByOwnerId(userId) >= MAX_OWNED_COMMUNITIES) {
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
        String query = q == null || q.isBlank() ? null : q.strip();
        if (query != null && query.codePointCount(0, query.length()) < 2) {
            throw new CommunityQueryTooShortException();
        }
        Integer afterMatchRank = cursor == null ? null : cursor.matchRank();
        String afterName = cursor == null ? null : cursor.nameKey();
        UUID afterId = cursor == null ? null : cursor.id();

        List<CommunityPreview> items = communityStore.findPreviews(
                query, afterMatchRank, afterName, afterId, viewerId, limit + 1
        );
        return toCommunityPageResult(items, limit);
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
        return toCommunityPageResult(items, limit);
    }

    @Override
    public CommunityDetails getCommunity(UUID communityId, UUID userId) {
        return getCommunityDetailsOrThrow(communityId, userId);
    }

    @Override
    @Transactional
    public CommunityDetails editCommunity(UUID communityId, UUID userId, CommunityChanges changes) {
        if (changes.name() != null) {
            communityStore.lockForCreation();
        }
        CommunityDetails communityDetails = getCommunityDetailsOrThrow(communityId, userId);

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
    @Transactional
    public void deleteCommunity(UUID userId, UUID communityId) {
        Community community = getCommunityOrThrow(communityId);
        ensureCanDeleteCommunity(userId, community);

        List<String> imageObjectKeys = postStore.findImageObjectKeysByCommunityId(communityId);
        communityStore.deleteById(communityId);
        imageObjectKeys.forEach(s3ImageDeletionEventStore::save);
    }

    @Override
    @Transactional
    public boolean joinCommunity(UUID communityId, UUID userId) {
        getCommunityOrThrow(communityId);

        return membershipStore.addMemberIfAbsent(communityId, userId);
    }

    @Override
    @Transactional
    public void leaveCommunity(UUID communityId, UUID userId) {
        getCommunityOrThrow(communityId);
        Membership membership = getMembershipOrThrow(userId, communityId);

        if (!membership.canLeave()) {
            throw new MemberCantLeaveCommunityException("Owner can't leave his community");
        }

        membershipStore.leaveCommunity(communityId, userId);
    }

    @Override
    @Transactional(readOnly = true)
    public FeedPageResult getCommunityPosts(UUID communityId, int limit, PostCursor cursor) {
        getCommunityOrThrow(communityId);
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
    public PostResult getPost(UUID postId) {
        PostPreview post = getPostPreviewOrThrow(postId);

        UserPreview author = userServicePort
                .getUserPreviews(Set.of(post.authorId()))
                .get(post.authorId());

        CatalogObjectPreview object = null;

        if (post.catalogObjectId() != null) {
            Integer objectId = Integer.valueOf(post.catalogObjectId());
            object = catalogServicePort
                    .resolveObjects(Set.of(objectId))
                    .get(objectId);
        }

        return PostResult.from(post, author, object);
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
        String requestHash = postRequestHasher.calculate(communityId, text, catalogObjectId, image);

        if (existingKey.isPresent()) {
            IdempotencyKey saved = existingKey.get();

            if (!saved.requestHash().equals(requestHash)) {
                throw new PostCreationException(PostCreationException.Reason.IDEMPOTENCY_CONFLICT);
            }

            Post post = saved.post();
            PostPreview preview = getPostPreviewOrThrow(post.id());
            return toPostResult(post, preview.imageObjectKey(),
                    getCatalogObjectsOrThrow(post.catalogObjectId() == null ?
                            List.of() :
                            List.of(post.catalogObjectId())), preview.commentCount());
        }

        if ((text == null || text.isBlank()) && image == null) {
            throw new PostCreationException(PostCreationException.Reason.EMPTY_CONTENT);
        }

        ensureCanPublishPost(communityId, userId);
        validatePostText(text);

        ensurePostCreationLimitNotExceeded(userId);

        String contentType = validatePostImage(image);
        Map<Integer, CatalogObjectPreview> objectPreviewMap = getCatalogObjectsOrThrow(
                catalogObjectId == null ? List.of() : List.of(catalogObjectId)
        );

        String imageObjectKey = uploadPostImage(image, contentType);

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

    @Override
    @Transactional
    public void deletePost(UUID postId, UUID userId) {
        PostPreview post = getPostPreviewOrThrow(postId);
        Community community = getCommunityOrThrow(post.communityId());

        ensureDeletePost(postId, userId, post, community);
        if (post.imageObjectKey() != null) {
            s3ImageDeletionEventStore.save(post.imageObjectKey());
        }
    }

    private CommunityDetails getCommunityDetailsOrThrow(UUID communityId, UUID userId) {
        return communityStore.findDetailsById(communityId, userId).orElseThrow(
                () -> new CommunityNotFoundException("Community not found")
        );
    }

    private Community getCommunityOrThrow(UUID communityId) {
        return communityStore.findById(communityId).orElseThrow(
                () -> new CommunityNotFoundException("Community not found")
        );
    }

    private Membership getMembershipOrThrow(UUID userId, UUID communityId) {
        return membershipStore.findMembership(communityId, userId).orElseThrow(
                () -> new MembershipNotFoundException("Membership not found")
        );
    }

    private PostPreview getPostPreviewOrThrow(UUID postId) {
        return postStore.findPreviewById(postId).orElseThrow(
                () -> new PostNotFoundException("Post not found")
        );
    }

    private void ensureCanDeleteCommunity(UUID userId, Community community) {
        if (!userId.equals(community.ownerId())) {
            throw new CommunityOwnershipRequiredException("Only the community owner can delete the community");
        }
    }

    private void ensureCanPublishPost(UUID communityId, UUID userId) {
        Community community = getCommunityOrThrow(communityId);
        Membership membership = membershipStore.findMembership(communityId, userId).orElseThrow(
                () -> new PostCreationException(PostCreationException.Reason.POSTING_FORBIDDEN)
        );

        if (community.postingPolicy().equals(PostingPolicy.OWNER_ONLY)
                && !membership.role().equals(MembershipRole.OWNER)) {
            throw new PostCreationException(PostCreationException.Reason.POSTING_FORBIDDEN);
        }
    }

    private void validatePostText(String postText) {
        if (postText != null && postText.codePointCount(0, postText.length()) > MAX_POST_TEXT_LENGTH) {
            throw new PostCreationException(PostCreationException.Reason.TEXT_TOO_LONG);
        }
    }

    private void ensurePostCreationLimitNotExceeded(UUID userId) {
        Instant now = Instant.now();
        Instant since = now.minus(1, ChronoUnit.HOURS);

        if (postCreationEventStore.countByAuthorIdAndCreatedAtAfter(userId, since) >= MAX_POSTS_PER_HOUR) {
            throw new PostCreationLimitExceededException();
        }
    }

    private String validatePostImage(MultipartFile image) {
        if (image != null) {
            try (InputStream input = image.getInputStream()) {
                return imageValidationPort.validate(input, image.getSize());
            } catch (IOException exception) {
                throw new CommunityOperationException("Failed to read post image", exception);
            }
        }

        return null;
    }

    private void ensureDeletePost(UUID postId, UUID userId, PostPreview post, Community community) {
        if (!userId.equals(post.authorId()) && !userId.equals(community.ownerId())) {
            throw new PostDeletionForbiddenException("Only the post author or community owner can delete the post");
        }
        postStore.delete(postId);
    }

    private Map<Integer, CatalogObjectPreview> getCatalogObjectsOrThrow(List<String> objects) {
        Set<Integer> objectIds = new HashSet<>();
        for (String object : objects) {
            int objectId;
            try {
                objectId = Integer.parseInt(object);
            } catch (NumberFormatException exception) {
                throw new PostCreationException(PostCreationException.Reason.INVALID_CATALOG_OBJECT_ID);
            }

            if (objectId < 1) {
                throw new PostCreationException(PostCreationException.Reason.INVALID_CATALOG_OBJECT_ID);
            }
            objectIds.add(objectId);
        }

        Map<Integer, CatalogObjectPreview> catalogServiceResponse =
                catalogServicePort.resolveObjects(objectIds);

        if (!catalogServiceResponse.keySet().containsAll(objectIds)) {
            throw new PostCreationException(PostCreationException.Reason.CATALOG_OBJECT_UNAVAILABLE);
        }

        return catalogServiceResponse;
    }

    private CommunityPageResult toCommunityPageResult(List<CommunityPreview> items, int limit) {
        CommunityCursor nextCursor = null;
        if (items.size() > limit) {
            items = items.subList(0, limit);
            CommunityPreview last = items.getLast();
            nextCursor = new CommunityCursor(last.matchRank(), last.nameKey(), last.id());
        }
        return new CommunityPageResult(items, nextCursor);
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

    private String uploadPostImage(MultipartFile image, String contentType) {
        if (image == null) {
            return null;
        }

        String imageObjectKey = "posts/" + UUID.randomUUID();
        try (InputStream inputStream = image.getInputStream()) {
            s3StoragePort.upload(imageObjectKey, inputStream, image.getSize(), contentType);
            deleteImageOnRollback(imageObjectKey);
        } catch (IOException exception) {
            throw new CommunityOperationException("Failed to read post image", exception);
        }
        return imageObjectKey;
    }

    private void deleteImageOnRollback(String objectKey) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) {
                            try {
                                template.executeWithoutResult(transactionStatus ->
                                        s3ImageDeletionEventStore.save(objectKey)
                                );
                            } catch (CannotCreateTransactionException | DataAccessResourceFailureException dbException) {
                                log.warn(
                                        "Failed to save image deletion task; attempting direct S3 deletion. object_key={}",
                                        objectKey,
                                        dbException
                                );
                                try {
                                    s3StoragePort.delete(objectKey);
                                } catch (ImageStorageException storageException) {
                                    log.error(
                                            "Image cleanup failed: task was not saved and direct S3 deletion failed. object_key={}",
                                            objectKey,
                                            storageException
                                    );

                                    registerOrphanImage(objectKey);
                                }
                            }
                        }
                    }
                }
        );
    }

    private void registerOrphanImage(String objectKey) {
        try {
            cleanupFilesWriter.append(objectKey);
        } catch (UncheckedIOException exception) {
            log.error(
                    "Failed to register orphan image for cleanup. object_key={}",
                    objectKey,
                    exception
            );
        }
    }
}
