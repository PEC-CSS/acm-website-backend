package com.pecacm.backend.services;

import com.pecacm.backend.entities.Project;
import com.pecacm.backend.entities.ProjectReview;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.ProjectReviewRequest;
import com.pecacm.backend.repository.ProjectRepository;
import com.pecacm.backend.repository.ProjectReviewRepository;
import com.pecacm.backend.response.ProjectReviewResponse;
import com.pecacm.backend.util.SecurityUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectReviewService {

    static final int MAX_LENGTH = 2000;

    private final ProjectReviewRepository reviewRepository;
    private final ProjectRepository projectRepository;
    private final UserService userService;

    public ProjectReviewService(ProjectReviewRepository reviewRepository, ProjectRepository projectRepository, UserService userService) {
        this.reviewRepository = reviewRepository;
        this.projectRepository = projectRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<ProjectReviewResponse> getReviews(Integer projectId, PageRequest pageRequest) {
        if (!projectRepository.existsById(projectId)) {
            throw projectNotFound();
        }
        return reviewRepository.findByProjectIdOrderByCreatedAtDescIdDesc(projectId, pageRequest)
                .stream().map(ProjectReviewResponse::from).toList();
    }

    @Transactional
    public ProjectReviewResponse addReview(Integer projectId, ProjectReviewRequest request) {
        validate(request);
        Project project = projectRepository.findById(projectId).orElseThrow(ProjectReviewService::projectNotFound);
        if (ProjectService.isOwner(project)) {
            throw new AcmException("You cannot review your own project", HttpStatus.FORBIDDEN);
        }
        User user = userService.getUserByEmail(SecurityUtils.currentEmail());
        if (reviewRepository.existsByProjectIdAndUserId(projectId, user.getId())) {
            throw new AcmException("You have already reviewed this project", HttpStatus.CONFLICT);
        }
        ProjectReview review = ProjectReview.builder()
                .project(project)
                .user(user)
                .rating(request.rating())
                .feedback(trimmed(request.feedback()))
                .build();
        return ProjectReviewResponse.from(reviewRepository.saveAndFlush(review));
    }

    @Transactional
    public ProjectReviewResponse updateReview(Integer projectId, Integer reviewId, ProjectReviewRequest request) {
        validate(request);
        ProjectReview review = findReview(projectId, reviewId);
        if (!isOwner(review)) {
            throw new AcmException("Only the author can edit a review", HttpStatus.FORBIDDEN);
        }
        review.setRating(request.rating());
        review.setFeedback(trimmed(request.feedback()));
        return ProjectReviewResponse.from(reviewRepository.saveAndFlush(review));
    }

    @Transactional
    public void deleteReview(Integer projectId, Integer reviewId) {
        ProjectReview review = findReview(projectId, reviewId);
        if (!isOwner(review) && !SecurityUtils.isEbOrAbove()) {
            throw new AcmException("You cannot delete this review", HttpStatus.FORBIDDEN);
        }
        reviewRepository.delete(review);
    }

    private ProjectReview findReview(Integer projectId, Integer reviewId) {
        return reviewRepository.findByIdAndProjectId(reviewId, projectId)
                .orElseThrow(() -> new AcmException("Review not found", HttpStatus.NOT_FOUND));
    }

    private static boolean isOwner(ProjectReview review) {
        return review.getUser().getEmail().equals(SecurityUtils.currentEmail());
    }

    private static AcmException projectNotFound() {
        return new AcmException("Project not found", HttpStatus.NOT_FOUND);
    }

    private static void validate(ProjectReviewRequest request) {
        if (request.rating() == null || request.rating() < 1 || request.rating() > 5) {
            throw new AcmException("rating must be between 1 and 5", HttpStatus.BAD_REQUEST);
        }
        if (request.feedback() != null && request.feedback().length() > MAX_LENGTH) {
            throw new AcmException("feedback cannot exceed " + MAX_LENGTH + " characters", HttpStatus.BAD_REQUEST);
        }
    }

    private static String trimmed(String feedback) {
        return feedback == null || feedback.isBlank() ? null : feedback.trim();
    }
}
