package ru.nsu.community.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.nsu.community.adapter.out.persistence.entity.IdempotencyKeyEntity;

import java.util.Optional;
import java.util.UUID;

public interface IdempotencyKeyJpaRepository extends JpaRepository<IdempotencyKeyEntity, UUID> {
    Optional<IdempotencyKeyEntity> findByUserIdAndKey(UUID userId, String key);
}
