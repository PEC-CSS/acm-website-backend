package com.pecacm.backend.repository;

import com.pecacm.backend.entities.ProjectComment;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectCommentRepository extends JpaRepository<ProjectComment, UUID> {
    List<ProjectComment> findByProjectIdOrderByCreatedAtAscIdAsc(UUID projectId, PageRequest pageRequest);

    Optional<ProjectComment> findByIdAndProjectId(UUID id, UUID projectId);
}
