package com.pecacm.backend.response;

import com.pecacm.backend.entities.ProjectComment;

import java.time.LocalDateTime;

public record ProjectCommentResponse(
        Integer id,
        Integer projectId,
        UserSummary user,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ProjectCommentResponse from(ProjectComment comment) {
        return new ProjectCommentResponse(
                comment.getId(),
                comment.getProject().getId(),
                UserSummary.from(comment.getUser()),
                comment.getContent(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }
}
