package com.pecacm.backend.repository;

import com.pecacm.backend.entities.ProjectComment;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectCommentRepository extends JpaRepository<ProjectComment, Integer> {
    List<ProjectComment> findByProjectIdOrderByCreatedAtAscIdAsc(Integer projectId, PageRequest pageRequest);

    Optional<ProjectComment> findByIdAndProjectId(Integer id, Integer projectId);
}
