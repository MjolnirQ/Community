package ru.nsu.community.application.port.out.store;

import ru.nsu.community.application.port.out.CommunityDetails;
import ru.nsu.community.application.port.out.CommunityPreview;
import ru.nsu.community.domain.model.Community;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommunityStore {
    void lockForCreation();

    Community save(Community community);

    List<CommunityPreview> findPreviews(
            String q,
            String afterName,
            UUID afterId,
            String viewerId,
            int fetchSize
    );

    Optional<Community> findById(UUID communityId);

    Optional<CommunityDetails> findDetailsById(UUID communityId, String viewerId);

    void deleteById(UUID communityId);

    long countByOwnerId(String ownerId);

    boolean existsByNameIgnoreCase(String name);
}
