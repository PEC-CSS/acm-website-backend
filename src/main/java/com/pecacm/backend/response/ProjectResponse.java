package com.pecacm.backend.response;

import com.pecacm.backend.entities.Project;
import com.pecacm.backend.entities.ProjectImage;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ProjectResponse(
        UUID id,
        String title,
        String description,
        List<String> techStack,
        String repoUrl,
        String demoUrl,
        boolean openToCollaboration,
        UserSummary owner,
        String coverImageUrl,
        List<ProjectImageResponse> images,
        long upvoteCount,
        boolean upvotedByMe,
        Double averageRating,
        long reviewCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ProjectResponse from(Project project, long upvoteCount, boolean upvotedByMe, Double averageRating, long reviewCount) {
        String cover = project.getImages().stream()
                .filter(ProjectImage::isCover)
                .map(ProjectImage::getImageUrl)
                .findFirst()
                .orElse(null);
        return new ProjectResponse(
                project.getId(),
                project.getTitle(),
                project.getDescription(),
                List.copyOf(project.getTechStack()),
                project.getRepoUrl(),
                project.getDemoUrl(),
                project.isOpenToCollaboration(),
                UserSummary.from(project.getOwner()),
                cover,
                project.getImages().stream().map(ProjectImageResponse::from).toList(),
                upvoteCount,
                upvotedByMe,
                averageRating == null ? null : Math.round(averageRating * 10) / 10.0,
                reviewCount,
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}
