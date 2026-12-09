package com.pecacm.backend.response;

import com.pecacm.backend.entities.PostEventReview;

import java.time.LocalDateTime;

public record PostEventReviewResponse(
        Integer eventId,
        String wentWell,
        String problemsFaced,
        String improvements,
        String generalNotes,
        UserSummary createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static PostEventReviewResponse from(PostEventReview review) {
        return new PostEventReviewResponse(
                review.getEvent().getId(),
                review.getWentWell(),
                review.getProblemsFaced(),
                review.getImprovements(),
                review.getGeneralNotes(),
                UserSummary.from(review.getCreatedBy()),
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }
}
