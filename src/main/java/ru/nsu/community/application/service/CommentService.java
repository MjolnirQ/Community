package ru.nsu.community.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.nsu.community.application.port.in.CommentCursor;
import ru.nsu.community.application.port.in.CommentDeletionForbiddenException;
import ru.nsu.community.application.port.in.CommentNotFoundException;
import ru.nsu.community.application.port.in.CommunityNotFoundException;
import ru.nsu.community.application.port.in.CommentCreationLimitExceededException;
import ru.nsu.community.application.port.in.CommentManagementUseCase;
import ru.nsu.community.application.port.in.CommentPageResult;
import ru.nsu.community.application.port.in.PostNotFoundException;
import ru.nsu.community.application.port.out.PostPreview;
import ru.nsu.community.application.port.out.store.CommentCreationEventStore;
import ru.nsu.community.application.port.out.store.CommentStore;
import ru.nsu.community.application.port.out.store.CommunityStore;
import ru.nsu.community.application.port.out.store.PostStore;
import ru.nsu.community.domain.model.Comment;
import ru.nsu.community.domain.model.Community;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CommentService implements CommentManagementUseCase {
    private final CommentStore commentStore;
    private final CommentCreationEventStore commentCreationEventStore;
    private final PostStore postStore;
    private final CommunityStore communityStore;

    @Override
    @Transactional(readOnly = true)
    public CommentPageResult getComments(UUID postId, int limit, CommentCursor cursor) {
        getPostPreviewOrThrow(postId);
        Instant afterCreatedAt = cursor == null ? null : cursor.afterCreatedAt();
        UUID afterId = cursor == null ? null : cursor.afterId();
        List<Comment> items = commentStore.findByPostId(postId, afterCreatedAt, afterId, limit + 1);

        CommentCursor nextCursor = null;
        if (items.size() > limit) {
            items = items.subList(0, limit);
            Comment last = items.getLast();
            nextCursor = new CommentCursor(last.createdAt(), last.id());
        }
        return new CommentPageResult(items, nextCursor);
    }

    @Override
    @Transactional
    public Comment createComment(UUID postId, UUID authorId, String text) {
        getPostPreviewOrThrow(postId);
        commentCreationEventStore.lockByAuthorId(authorId);

        ensureCreateComment(authorId);

        Instant createdAt = Instant.now();
        commentCreationEventStore.save(authorId, createdAt);

        return commentStore.save(new Comment(
                null,
                postId,
                authorId,
                text,
                createdAt
        ));
    }

    @Override
    @Transactional
    public void deleteComment(UUID commentId, UUID userId) {
        Comment comment = getCommentOrThrow(commentId);
        PostPreview post = getPostPreviewOrThrow(comment.postId());
        Community community = getCommunityOrThrow(post.communityId());

        ensureDeleteComment(userId, comment, community);
        commentStore.deleteById(commentId);
    }

    private void ensureCreateComment(UUID authorId) {
        if (commentCreationEventStore.existsByAuthorIdAndCreatedAtAfter(
                authorId,
                Instant.now().minus(10, ChronoUnit.SECONDS)
        )) {
            throw new CommentCreationLimitExceededException();
        }
    }

    private void ensureDeleteComment(UUID userId, Comment comment, Community community) {
        if (!userId.equals(comment.authorId()) && !userId.equals(community.ownerId())) {
            throw new CommentDeletionForbiddenException(
                    "Only the comment author or community owner can delete the comment"
            );
        }
    }

    private Comment getCommentOrThrow(UUID commentId) {
        return commentStore.findById(commentId).orElseThrow(
                () -> new CommentNotFoundException("Comment not found")
        );
    }

    private Community getCommunityOrThrow(UUID communityId) {
        return communityStore.findById(communityId).orElseThrow(
                () -> new CommunityNotFoundException("Community not found")
        );
    }

    private PostPreview getPostPreviewOrThrow(UUID postId) {
        return postStore.findPreviewById(postId).orElseThrow(
                () -> new PostNotFoundException("Post not found")
        );
    }
}
