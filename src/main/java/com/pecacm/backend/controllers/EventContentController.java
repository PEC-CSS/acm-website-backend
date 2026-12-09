package com.pecacm.backend.controllers;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.CommentRequest;
import com.pecacm.backend.model.EventResourceRequest;
import com.pecacm.backend.model.PostEventReviewRequest;
import com.pecacm.backend.response.CommentResponse;
import com.pecacm.backend.response.EventImageResponse;
import com.pecacm.backend.response.EventResourceResponse;
import com.pecacm.backend.response.PostEventReviewResponse;
import com.pecacm.backend.services.EventCommentService;
import com.pecacm.backend.services.EventMediaService;
import com.pecacm.backend.services.PostEventReviewService;
import jakarta.annotation.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/* Everything nested under a single event: images, resources, review and comments */
@RestController
@RequestMapping("/events/{eventId}")
public class EventContentController {

    private final EventMediaService mediaService;
    private final PostEventReviewService reviewService;
    private final EventCommentService commentService;

    public EventContentController(EventMediaService mediaService, PostEventReviewService reviewService, EventCommentService commentService) {
        this.mediaService = mediaService;
        this.reviewService = reviewService;
        this.commentService = commentService;
    }

    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(Constants.HAS_ROLE_EB_AND_ABOVE)
    public ResponseEntity<EventImageResponse> addImage(@PathVariable Integer eventId,
                                                       @RequestParam("file") MultipartFile file,
                                                       @RequestParam(value = "isCover", defaultValue = "false") boolean isCover,
                                                       @RequestParam(value = "displayOrder", required = false) Integer displayOrder) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mediaService.addImage(eventId, file, isCover, displayOrder));
    }

    @DeleteMapping("/images/{imageId}")
    @PreAuthorize(Constants.HAS_ROLE_EB_AND_ABOVE)
    public ResponseEntity<Void> deleteImage(@PathVariable Integer eventId, @PathVariable Integer imageId) {
        mediaService.deleteImage(eventId, imageId);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/images/{imageId}/cover")
    @PreAuthorize(Constants.HAS_ROLE_EB_AND_ABOVE)
    public ResponseEntity<EventImageResponse> setCover(@PathVariable Integer eventId, @PathVariable Integer imageId) {
        return ResponseEntity.ok(mediaService.setCover(eventId, imageId));
    }

    @PostMapping("/resources")
    @PreAuthorize(Constants.HAS_ROLE_EB_AND_ABOVE)
    public ResponseEntity<EventResourceResponse> addResource(@PathVariable Integer eventId, @RequestBody EventResourceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mediaService.addResource(eventId, request));
    }

    @GetMapping("/review")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<PostEventReviewResponse> getReview(@PathVariable Integer eventId) {
        return ResponseEntity.ok(reviewService.getReview(eventId));
    }

    @PostMapping("/review")
    @PreAuthorize(Constants.HAS_ROLE_CORE_AND_ABOVE)
    public ResponseEntity<PostEventReviewResponse> createReview(@PathVariable Integer eventId, @RequestBody PostEventReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.createReview(eventId, request));
    }

    @PutMapping("/review")
    @PreAuthorize(Constants.HAS_ROLE_CORE_AND_ABOVE)
    public ResponseEntity<PostEventReviewResponse> updateReview(@PathVariable Integer eventId, @RequestBody PostEventReviewRequest request) {
        return ResponseEntity.ok(reviewService.updateReview(eventId, request));
    }

    @GetMapping("/comments")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<List<CommentResponse>> getComments(@PathVariable Integer eventId, @RequestParam @Nullable Integer offset, @RequestParam @Nullable Integer pageSize) {
        if (offset == null) offset = 0;
        if (pageSize == null) pageSize = 20;

        if (offset < 0) throw new AcmException("offset cannot be < 0", HttpStatus.BAD_REQUEST);
        if (pageSize <= 0) throw new AcmException("pageSize must be >= 0", HttpStatus.BAD_REQUEST);

        return ResponseEntity.ok(commentService.getComments(eventId, PageRequest.of(offset, pageSize)));
    }

    @PostMapping("/comments")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<CommentResponse> addComment(@PathVariable Integer eventId, @RequestBody CommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(commentService.addComment(eventId, request));
    }

    @PutMapping("/comments/{commentId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<CommentResponse> updateComment(@PathVariable Integer eventId, @PathVariable Integer commentId, @RequestBody CommentRequest request) {
        return ResponseEntity.ok(commentService.updateComment(eventId, commentId, request));
    }

    @DeleteMapping("/comments/{commentId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<Void> deleteComment(@PathVariable Integer eventId, @PathVariable Integer commentId) {
        commentService.deleteComment(eventId, commentId);
        return ResponseEntity.ok().build();
    }
}
