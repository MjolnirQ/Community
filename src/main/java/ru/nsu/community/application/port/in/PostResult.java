package ru.nsu.community.application.port.in;

import ru.nsu.community.application.port.out.CatalogObjectPreview;
import ru.nsu.community.application.port.out.UserPreview;
import ru.nsu.community.domain.model.Post;

public record PostResult(
        Post post,
        UserPreview author,
        String imageObjectKey,
        CatalogObjectPreview catalogObject,
        long commentCount
) {}
