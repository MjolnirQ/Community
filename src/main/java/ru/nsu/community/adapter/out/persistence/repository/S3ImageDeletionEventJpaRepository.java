package ru.nsu.community.adapter.out.persistence.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.nsu.community.adapter.out.persistence.entity.S3ImageDeletionEventEntity;

import java.util.List;
import java.util.UUID;

@Repository
public interface S3ImageDeletionEventJpaRepository extends JpaRepository<S3ImageDeletionEventEntity, UUID> {
    @Query(value = """
        SELECT *
        FROM s3_image_deletion_event
        LIMIT :limit
        """, nativeQuery = true)
    List<S3ImageDeletionEventEntity> findBatch(@Param("limit") int limit);

    @Modifying
    @Transactional
    @Query("""
            UPDATE S3ImageDeletionEventEntity event
            SET event.attempts = event.attempts + 1
            WHERE event.id IN :ids
            """)
    void incrementAttempts(@Param("ids") List<UUID> ids);
}
