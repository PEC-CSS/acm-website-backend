package com.pecacm.backend.repository;

import com.pecacm.backend.entities.ProjectUpvote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProjectUpvoteRepository extends JpaRepository<ProjectUpvote, Integer> {
    long countByProjectId(Integer projectId);

    boolean existsByProjectIdAndUserId(Integer projectId, Integer userId);

    Optional<ProjectUpvote> findByProjectIdAndUserId(Integer projectId, Integer userId);
}
