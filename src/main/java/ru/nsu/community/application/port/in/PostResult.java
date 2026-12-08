package ru.nsu.community.application.port.in;

import ru.nsu.community.application.port.out.CatalogObjectPreview;
import ru.nsu.community.application.port.out.PostPreview;
import ru.nsu.community.application.port.out.UserPreview;
import ru.nsu.community.domain.model.Post;

public record PostResult(
        Post post,
        UserPreview author,
        String imageObjectKey,
        CatalogObjectPreview catalogObject,
        long commentCount
) {
    public static PostResult from(
            PostPreview preview,
            UserPreview author,
            CatalogObjectPreview catalogObject
    ) {
        Post post = new Post(
                preview.id(),
                preview.communityId(),
                preview.authorId(),
                preview.text(),
                preview.catalogObjectId(),
                preview.createdAt()
        );

        return new PostResult(
                post,
                author,
                preview.imageObjectKey(),
                catalogObject,
                preview.commentCount()
        );
    }
}
