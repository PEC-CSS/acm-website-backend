package com.pecacm.backend.services;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.PostEventReview;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.PostEventReviewRequest;
import com.pecacm.backend.repository.EventRepository;
import com.pecacm.backend.repository.PostEventReviewRepository;
import com.pecacm.backend.response.PostEventReviewResponse;
import com.pecacm.backend.util.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostEventReviewService {

    private final PostEventReviewRepository reviewRepository;
    private final EventRepository eventRepository;
    private final UserService userService;

    public PostEventReviewService(PostEventReviewRepository reviewRepository, EventRepository eventRepository, UserService userService) {
        this.reviewRepository = reviewRepository;
        this.eventRepository = eventRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public PostEventReviewResponse getReview(Integer eventId) {
        return PostEventReviewResponse.from(findReview(eventId));
    }

    @Transactional
    public PostEventReviewResponse createReview(Integer eventId, PostEventReviewRequest request) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new AcmException("Event not found", HttpStatus.NOT_FOUND));
        if (reviewRepository.existsByEventId(eventId)) {
            throw new AcmException("This event already has a review", HttpStatus.CONFLICT);
        }
        PostEventReview review = PostEventReview.builder()
                .event(event)
                .createdBy(userService.getUserByEmail(SecurityUtils.currentEmail()))
                .build();
        apply(review, request);
        return PostEventReviewResponse.from(reviewRepository.saveAndFlush(review));
    }

    @Transactional
    public PostEventReviewResponse updateReview(Integer eventId, PostEventReviewRequest request) {
        PostEventReview review = findReview(eventId);
        apply(review, request);
        return PostEventReviewResponse.from(reviewRepository.saveAndFlush(review));
    }

    private PostEventReview findReview(Integer eventId) {
        return reviewRepository.findByEventId(eventId)
                .orElseThrow(() -> new AcmException("No review found for this event", HttpStatus.NOT_FOUND));
    }

    private static void apply(PostEventReview review, PostEventReviewRequest request) {
        review.setWentWell(request.wentWell());
        review.setProblemsFaced(request.problemsFaced());
        review.setImprovements(request.improvements());
        review.setGeneralNotes(request.generalNotes());
    }
}
