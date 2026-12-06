package ru.nsu.community.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.nsu.community.adapter.out.persistence.entity.PostImageEntity;

import java.util.UUID;

public interface PostImageJpaRepository extends JpaRepository<PostImageEntity, UUID> {}
