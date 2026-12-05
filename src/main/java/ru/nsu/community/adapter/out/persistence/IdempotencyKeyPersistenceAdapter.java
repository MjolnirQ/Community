package ru.nsu.community.adapter.out.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.out.persistence.entity.IdempotencyKeyEntity;
import ru.nsu.community.adapter.out.persistence.entity.PostEntity;
import ru.nsu.community.adapter.out.persistence.repository.IdempotencyKeyJpaRepository;
import ru.nsu.community.adapter.out.persistence.repository.PostJpaRepository;
import ru.nsu.community.application.port.out.IdempotencyKey;
import ru.nsu.community.application.port.out.store.IdempotencyKeyStore;
import ru.nsu.community.domain.model.Post;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class IdempotencyKeyPersistenceAdapter implements IdempotencyKeyStore {
    private final IdempotencyKeyJpaRepository jpaRepository;
    private final PostJpaRepository postJpaRepository;

    @Override
    public Optional<IdempotencyKey> findByUserIdAndKey(UUID userId, String key) {
        return jpaRepository.findByUserIdAndKey(userId, key).map(this::toKey);
    }

    @Override
    public void save(IdempotencyKey key) {
        jpaRepository.save(toEntity(key));
    }

    private IdempotencyKey toKey(IdempotencyKeyEntity entity) {
        return new IdempotencyKey(
                entity.getUserId(),
                entity.getKey(),
                entity.getRequestHash(),
                toDomainPost(entity.getPost()),
                entity.getCreatedAt()
        );
    }

    private IdempotencyKeyEntity toEntity(IdempotencyKey key) {
        return IdempotencyKeyEntity.builder()
                .userId(key.userId())
                .key(key.key())
                .requestHash(key.requestHash())
                .post(postJpaRepository.getReferenceById(key.post().id()))
                .createdAt(key.createdAt())
                .build();
    }

    private Post toDomainPost(PostEntity entity) {
        return new Post(
                entity.getId(),
                entity.getCommunity().getId(),
                entity.getAuthorId(),
                entity.getText(),
                entity.getCatalogObjectId(),
                entity.getCreatedAt()
        );
    }
}
