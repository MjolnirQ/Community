package ru.nsu.community.application.port.out.store;

import ru.nsu.community.application.port.out.IdempotencyKey;

import java.util.Optional;
import java.util.UUID;

public interface IdempotencyKeyStore {
    Optional<IdempotencyKey> findByUserIdAndKey(UUID userId, String key);

    void save(IdempotencyKey key);
}
