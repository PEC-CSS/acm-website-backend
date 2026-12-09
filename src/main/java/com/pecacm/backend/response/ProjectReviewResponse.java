package com.pecacm.backend.response;

import com.pecacm.backend.entities.ProjectReview;

import java.time.LocalDateTime;

public record ProjectReviewResponse(
        Integer id,
        Integer projectId,
        UserSummary user,
        int rating,
        String feedback,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ProjectReviewResponse from(ProjectReview review) {
        return new ProjectReviewResponse(
                review.getId(),
                review.getProject().getId(),
                UserSummary.from(review.getUser()),
                review.getRating(),
                review.getFeedback(),
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }
}
