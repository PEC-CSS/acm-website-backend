package com.pecacm.backend.repository;

import com.pecacm.backend.entities.ProjectReview;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectReviewRepository extends JpaRepository<ProjectReview, UUID> {
    List<ProjectReview> findByProjectIdOrderByCreatedAtDescIdDesc(UUID projectId, PageRequest pageRequest);

    Optional<ProjectReview> findByIdAndProjectId(UUID id, UUID projectId);

    boolean existsByProjectIdAndUserId(UUID projectId, Integer userId);

    long countByProjectId(UUID projectId);

    @Query("SELECT AVG(r.rating) FROM ProjectReview r WHERE r.project.id = :projectId")
    Double findAverageRating(@Param("projectId") UUID projectId);
}
