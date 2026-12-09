package com.pecacm.backend.response;

import com.pecacm.backend.entities.EventComment;

import java.time.LocalDateTime;

public record CommentResponse(
        Integer id,
        Integer eventId,
        UserSummary user,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static CommentResponse from(EventComment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getEvent().getId(),
                UserSummary.from(comment.getUser()),
                comment.getContent(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }
}
