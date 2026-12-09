package com.pecacm.backend.controllers;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.CommentRequest;
import com.pecacm.backend.model.ProjectReviewRequest;
import com.pecacm.backend.response.ProjectCommentResponse;
import com.pecacm.backend.response.ProjectReviewResponse;
import com.pecacm.backend.services.ProjectCommentService;
import com.pecacm.backend.services.ProjectReviewService;
import jakarta.annotation.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/* Reviews and comments under a single project */
@RestController
@RequestMapping("/projects/{projectId}")
public class ProjectFeedbackController {

    private final ProjectReviewService reviewService;
    private final ProjectCommentService commentService;

    public ProjectFeedbackController(ProjectReviewService reviewService, ProjectCommentService commentService) {
        this.reviewService = reviewService;
        this.commentService = commentService;
    }

    @GetMapping("/reviews")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<List<ProjectReviewResponse>> getReviews(@PathVariable Integer projectId, @RequestParam @Nullable Integer offset, @RequestParam @Nullable Integer pageSize) {
        return ResponseEntity.ok(reviewService.getReviews(projectId, page(offset, pageSize)));
    }

    @PostMapping("/reviews")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<ProjectReviewResponse> addReview(@PathVariable Integer projectId, @RequestBody ProjectReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.addReview(projectId, request));
    }

    @PutMapping("/reviews/{reviewId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<ProjectReviewResponse> updateReview(@PathVariable Integer projectId, @PathVariable Integer reviewId, @RequestBody ProjectReviewRequest request) {
        return ResponseEntity.ok(reviewService.updateReview(projectId, reviewId, request));
    }

    @DeleteMapping("/reviews/{reviewId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<Void> deleteReview(@PathVariable Integer projectId, @PathVariable Integer reviewId) {
        reviewService.deleteReview(projectId, reviewId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/comments")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<List<ProjectCommentResponse>> getComments(@PathVariable Integer projectId, @RequestParam @Nullable Integer offset, @RequestParam @Nullable Integer pageSize) {
        return ResponseEntity.ok(commentService.getComments(projectId, page(offset, pageSize)));
    }

    @PostMapping("/comments")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<ProjectCommentResponse> addComment(@PathVariable Integer projectId, @RequestBody CommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(commentService.addComment(projectId, request));
    }

    @PutMapping("/comments/{commentId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<ProjectCommentResponse> updateComment(@PathVariable Integer projectId, @PathVariable Integer commentId, @RequestBody CommentRequest request) {
        return ResponseEntity.ok(commentService.updateComment(projectId, commentId, request));
    }

    @DeleteMapping("/comments/{commentId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<Void> deleteComment(@PathVariable Integer projectId, @PathVariable Integer commentId) {
        commentService.deleteComment(projectId, commentId);
        return ResponseEntity.ok().build();
    }

    private static PageRequest page(Integer offset, Integer pageSize) {
        if (offset == null) offset = 0;
        if (pageSize == null) pageSize = 20;

        if (offset < 0) throw new AcmException("offset cannot be < 0", HttpStatus.BAD_REQUEST);
        if (pageSize <= 0) throw new AcmException("pageSize must be >= 0", HttpStatus.BAD_REQUEST);
        return PageRequest.of(offset, pageSize);
    }
}
