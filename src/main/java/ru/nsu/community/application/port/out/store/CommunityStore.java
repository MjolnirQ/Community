package ru.nsu.community.application.port.out.store;

import org.springframework.data.repository.query.Param;
import ru.nsu.community.adapter.out.persistence.repository.CommunityJpaRepository;
import ru.nsu.community.application.port.out.CommunityChanges;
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
            UUID viewerId,
            int fetchSize
    );

    List<CommunityPreview> findCommunityPreviewsByMemberId(
            UUID memberId,
            String afterName,
            UUID afterId,
            UUID viewerId,
            int fetchSize
    );

    void update(UUID communityId, CommunityChanges changes);

    Optional<Community> findById(UUID communityId);

    Optional<CommunityDetails> findDetailsById(UUID communityId, UUID viewerId);

    void deleteById(UUID communityId);

    long countByOwnerId(UUID ownerId);

    boolean existsByNameIgnoreCase(String name);

}
