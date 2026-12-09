package com.pecacm.backend.repository;

import com.pecacm.backend.entities.ProjectReview;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProjectReviewRepository extends JpaRepository<ProjectReview, Integer> {
    List<ProjectReview> findByProjectIdOrderByCreatedAtDescIdDesc(Integer projectId, PageRequest pageRequest);

    Optional<ProjectReview> findByIdAndProjectId(Integer id, Integer projectId);

    boolean existsByProjectIdAndUserId(Integer projectId, Integer userId);

    long countByProjectId(Integer projectId);

    @Query("SELECT AVG(r.rating) FROM ProjectReview r WHERE r.project.id = :projectId")
    Double findAverageRating(@Param("projectId") Integer projectId);
}
