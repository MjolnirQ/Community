package ru.nsu.community.adapter.out.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.out.persistence.entity.CommunityEntity;
import ru.nsu.community.adapter.out.persistence.repository.CommunityJpaRepository;
import ru.nsu.community.application.port.in.CommunityNotFoundException;
import ru.nsu.community.application.port.out.CommunityChanges;
import ru.nsu.community.application.port.out.CommunityDetails;
import ru.nsu.community.application.port.out.CommunityPreview;
import ru.nsu.community.application.port.out.store.CommunityStore;
import ru.nsu.community.domain.model.Community;
import ru.nsu.community.domain.model.MembershipRole;
import ru.nsu.community.domain.model.PostingPolicy;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CommunityPersistenceAdapter implements CommunityStore {
    private final CommunityJpaRepository jpaRepository;

    @Override
    public void lockForCreation() {
        jpaRepository.lockForCreation();
    }

    @Override
    public Community save(Community community) {
        return toDomain(jpaRepository.save(toEntity(community)));
    }

    @Override
    public List<CommunityPreview> findPreviews(
            String q, Integer afterMatchRank, String afterName, UUID afterId, UUID viewerId, int fetchSize
    ) {
        String query = q == null ? null : q.toLowerCase(Locale.ROOT);
        String escapedQuery = query == null ? null : escapeLike(query);
        return jpaRepository.findCommunityPreviews(
                        query, escapedQuery == null ? null : escapedQuery + "%",
                        escapedQuery == null ? null : "%" + escapedQuery + "%",
                        afterMatchRank, afterName, afterId, viewerId, fetchSize
                )
                .stream()
                .map(this::toPreview)
                .toList();
    }

    @Override
    public List<CommunityPreview> findCommunityPreviewsByMemberId(UUID memberId, String afterName, UUID afterId, UUID viewerId, int fetchSize) {
        return jpaRepository.findCommunityPreviewsByMemberId(memberId, afterName, afterId, viewerId, fetchSize)
                .stream()
                .map(this::toPreview)
                .toList();
    }

    @Override
    public void update(UUID communityId, CommunityChanges changes) {
        CommunityEntity community = jpaRepository.findById(communityId).orElseThrow(
                () -> new CommunityNotFoundException("Community not found")
        );

        PostingPolicy newPolicy = changes.postingPolicy();
        String newName = changes.name();

        if (newPolicy != null) {
            community.setPostingPolicy(newPolicy);
        }

        if (newName != null) {
            community.setName(newName);
        }
        if (changes.rules() != null) {
            community.setRules(changes.rules());
        }
    }

    @Override
    public Optional<Community> findById(UUID communityId) {
        return jpaRepository.findById(communityId).map(this::toDomain);
    }

    @Override
    public Optional<CommunityDetails> findDetailsById(UUID communityId, UUID viewerId) {
        return jpaRepository.findDetailsById(communityId, viewerId).map(this::toDetails);
    }

    @Override
    public void deleteById(UUID communityId) {
        jpaRepository.deleteById(communityId);
    }

    @Override
    public long countByOwnerId(UUID ownerId) {
        return jpaRepository.countByOwnerId(ownerId);
    }

    @Override
    public boolean existsByNameIgnoreCase(String name) {
        return jpaRepository.existsByNameIgnoreCase(name);
    }

    private Community toDomain(CommunityEntity entity) {
        return new Community(
                entity.getId(),
                entity.getName(),
                entity.getOwnerId(),
                entity.getPostingPolicy(),
                entity.getRules(),
                entity.getCreatedAt()
        );
    }

    private CommunityEntity toEntity(Community community) {
        return CommunityEntity.builder()
                .id(community.id())
                .name(community.name())
                .ownerId(community.ownerId())
                .postingPolicy(community.postingPolicy())
                .rules(community.rules())
                .createdAt(community.createdAt())
                .build();
    }

    private CommunityDetails toDetails(CommunityJpaRepository.CommunityDetailsRow row) {
        String role = row.getMyMembership();
        return new CommunityDetails(
                row.getId(),
                row.getName(),
                row.getOwnerId(),
                PostingPolicy.valueOf(row.getPostingPolicy()),
                row.getRules(),
                row.getMemberCount(),
                role == null ? null : MembershipRole.valueOf(role)
        );
    }

    private CommunityPreview toPreview(CommunityJpaRepository.CommunityPreviewRow row) {
        String role = row.getMyMembership();
        return new CommunityPreview(
                row.getId(),
                row.getName(),
                row.getNameKey(),
                row.getMatchRank(),
                row.getMemberCount(),
                role == null ? null : MembershipRole.valueOf(role)
        );
    }

    private String escapeLike(String query) {
        return query.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
