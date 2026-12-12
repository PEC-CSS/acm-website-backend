package com.pecacm.backend.repository;

import com.pecacm.backend.entities.ProjectUpvote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProjectUpvoteRepository extends JpaRepository<ProjectUpvote, UUID> {
    long countByProjectId(UUID projectId);

    boolean existsByProjectIdAndUserId(UUID projectId, Integer userId);

    Optional<ProjectUpvote> findByProjectIdAndUserId(UUID projectId, Integer userId);
}
