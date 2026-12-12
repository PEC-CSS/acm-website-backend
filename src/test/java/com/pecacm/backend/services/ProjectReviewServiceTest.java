package com.pecacm.backend.services;

import com.pecacm.backend.entities.Project;
import com.pecacm.backend.entities.ProjectReview;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.ProjectReviewRequest;
import com.pecacm.backend.repository.ProjectRepository;
import com.pecacm.backend.repository.ProjectReviewRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectReviewServiceTest {

    @Mock
    private ProjectReviewRepository reviewRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private UserService userService;
    @InjectMocks
    private ProjectReviewService reviewService;

    private static final UUID PROJECT_ID = UUID.randomUUID();
    private static final UUID REVIEW_ID = UUID.randomUUID();

    private final User author = User.builder().id(5).email("author@pec.edu.in").build();
    private final Project project = Project.builder().id(PROJECT_ID).owner(User.builder().id(1).email("owner@pec.edu.in").build()).build();
    private final ProjectReview review = ProjectReview.builder().id(REVIEW_ID).project(project).user(author).rating(4).build();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String email, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, null, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    private static HttpStatus statusOf(AcmException ex) {
        return ex.getStatus();
    }

    @Test
    void ownerCannotReviewOwnProject() {
        loginAs("owner@pec.edu.in", "Member");
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project));

        AcmException ex = assertThrows(AcmException.class, () -> reviewService.addReview(PROJECT_ID, new ProjectReviewRequest(5, "great")));
        assertEquals(HttpStatus.FORBIDDEN, statusOf(ex));
        verify(reviewRepository, never()).saveAndFlush(any());
    }

    @Test
    void secondReviewIsRejected() {
        loginAs("author@pec.edu.in", "Member");
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project));
        when(userService.getUserByEmail("author@pec.edu.in")).thenReturn(author);
        when(reviewRepository.existsByProjectIdAndUserId(PROJECT_ID, 5)).thenReturn(true);

        AcmException ex = assertThrows(AcmException.class, () -> reviewService.addReview(PROJECT_ID, new ProjectReviewRequest(3, null)));
        assertEquals(HttpStatus.CONFLICT, statusOf(ex));
    }

    @Test
    void ratingOutsideRangeIsRejected() {
        for (Integer rating : new Integer[]{null, 0, 6}) {
            AcmException ex = assertThrows(AcmException.class, () -> reviewService.addReview(PROJECT_ID, new ProjectReviewRequest(rating, null)));
            assertEquals(HttpStatus.BAD_REQUEST, statusOf(ex));
        }
    }

    @Test
    void otherMemberCannotEditOrDelete() {
        loginAs("other@pec.edu.in", "Member");
        when(reviewRepository.findByIdAndProjectId(REVIEW_ID, PROJECT_ID)).thenReturn(Optional.of(review));

        assertEquals(HttpStatus.FORBIDDEN, statusOf(assertThrows(AcmException.class, () -> reviewService.updateReview(PROJECT_ID, REVIEW_ID, new ProjectReviewRequest(1, null)))));
        assertEquals(HttpStatus.FORBIDDEN, statusOf(assertThrows(AcmException.class, () -> reviewService.deleteReview(PROJECT_ID, REVIEW_ID))));
    }

    @Test
    void executiveBodyCanDeleteButNotEdit() {
        loginAs("eb@pec.edu.in", "ExecutiveBody");
        when(reviewRepository.findByIdAndProjectId(REVIEW_ID, PROJECT_ID)).thenReturn(Optional.of(review));

        assertThrows(AcmException.class, () -> reviewService.updateReview(PROJECT_ID, REVIEW_ID, new ProjectReviewRequest(1, null)));
        reviewService.deleteReview(PROJECT_ID, REVIEW_ID);
        verify(reviewRepository).delete(review);
    }
}
