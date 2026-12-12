package com.pecacm.backend.repository;

import com.pecacm.backend.entities.ProjectImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ProjectImageRepository extends JpaRepository<ProjectImage, UUID> {
    @Query("SELECT i.storageKey FROM ProjectImage i WHERE i.project.id = :projectId")
    List<String> findStorageKeysByProjectId(@Param("projectId") UUID projectId);
}
