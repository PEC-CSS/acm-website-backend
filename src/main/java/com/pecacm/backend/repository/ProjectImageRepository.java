package com.pecacm.backend.repository;

import com.pecacm.backend.entities.ProjectImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectImageRepository extends JpaRepository<ProjectImage, Integer> {
    @Query("SELECT i.publicId FROM ProjectImage i WHERE i.project.id = :projectId")
    List<String> findPublicIdsByProjectId(@Param("projectId") Integer projectId);
}
