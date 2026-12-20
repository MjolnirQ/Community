package ru.nsu.community.adapter.in.web;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.in.web.cursor.PostCursorCodec;
import ru.nsu.community.adapter.in.web.dto.CatalogObjectResponse;
import ru.nsu.community.adapter.in.web.dto.FeedPage;
import ru.nsu.community.adapter.in.web.dto.PostResponse;
import ru.nsu.community.application.port.in.FeedPageResult;
import ru.nsu.community.application.port.in.PostResult;
import ru.nsu.community.application.port.out.CatalogObjectPreview;
import ru.nsu.community.application.port.out.PostPreview;
import ru.nsu.community.application.port.out.UserPreview;
import ru.nsu.community.application.port.out.store.S3StoragePort;
import ru.nsu.community.domain.model.Post;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PostResponseMapper {
    private static final int TEXT_LIMIT = 300;
    private static final String ELLIPSIS = "...";

    private final S3StoragePort s3StoragePort;
    private final PostCursorCodec postCursorCodec;

    public FeedPage toFeedPage(FeedPageResult page) {
        List<PostResponse> items = page.items().stream()
                .map(preview -> {
                    UserPreview author =
                            page.authors().get(preview.authorId());

                    CatalogObjectPreview catalogObject =
                            preview.catalogObjectId() == null
                                    ? null
                                    : page.catalogObjects().get(
                                    Integer.parseInt(preview.catalogObjectId())
                            );

                    return toPreviewResponse(preview, author, catalogObject);
                })
                .toList();

        return new FeedPage(items, postCursorCodec.encode(page.nextCursor()));
    }

    public PostResponse toPostResponse(PostResult result) {
        return toPostResponse(result.post(), result.author(), result.imageObjectKey(),
                result.catalogObject(), result.commentCount());
    }

    public PostResponse toPostResponse(
            Post post, UserPreview author, String imageObjectKey,
            CatalogObjectPreview catalogObject, long commentCount
    ) {
        return new PostResponse(
                post.id(), post.communityId(), post.authorId(), toAuthorResponse(author),
                post.text(), toImageUrl(imageObjectKey), toCatalogObjectResponse(catalogObject),
                post.createdAt(), commentCount
        );
    }

    public PostResponse toPreviewResponse(
            PostPreview preview, UserPreview author, CatalogObjectPreview catalogObject
    ) {
        return new PostResponse(
                preview.id(), preview.communityId(), preview.authorId(), toAuthorResponse(author),
                shortenText(preview.text()), toImageUrl(preview.imageObjectKey()), toCatalogObjectResponse(catalogObject),
                preview.createdAt(), preview.commentCount()
        );
    }

    private CatalogObjectResponse toCatalogObjectResponse(CatalogObjectPreview object) {
        if (object == null) {
            return null;
        }
        CatalogObjectPreview.RatingSummary rating = object.ratingSummary();
        CatalogObjectResponse.RatingSummary ratingResponse = rating == null
                ? null
                : new CatalogObjectResponse.RatingSummary(
                rating.average(),
                rating.count()
        );
        return new CatalogObjectResponse(
                object.id(), object.title(), object.categoryId(), object.imageUrl(), ratingResponse
        );
    }

    private PostResponse.AuthorResponse toAuthorResponse(UserPreview author) {
        return author == null ? null : new PostResponse.AuthorResponse(
                author.id(), author.username(), author.avatarUrl()
        );
    }

    private String toImageUrl(String objectKey) {
        return objectKey == null ? null : s3StoragePort.createDownloadUrl(objectKey);
    }

    private String shortenText(String text) {
        if (text == null || text.codePointCount(0, text.length()) <= TEXT_LIMIT) {
            return text;
        }
        int end = text.offsetByCodePoints(0, TEXT_LIMIT - ELLIPSIS.length());
        return text.substring(0, end) + ELLIPSIS;
    }
}
