package com.pecacm.backend.services;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.EventComment;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.CommentRequest;
import com.pecacm.backend.repository.EventCommentRepository;
import com.pecacm.backend.repository.EventRepository;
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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventCommentServiceTest {

    @Mock
    private EventCommentRepository commentRepository;
    @Mock
    private EventRepository eventRepository;
    @Mock
    private UserService userService;
    @InjectMocks
    private EventCommentService commentService;

    private final EventComment comment = EventComment.builder()
            .id(1)
            .event(Event.builder().id(10).build())
            .user(User.builder().id(5).email("owner@pec.edu.in").build())
            .content("original")
            .build();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String email, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, null, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
        when(commentRepository.findByIdAndEventId(1, 10)).thenReturn(Optional.of(comment));
    }

    @Test
    void ownerCanEdit() {
        loginAs("owner@pec.edu.in", "Member");
        when(commentRepository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));

        assertEquals("edited", commentService.updateComment(10, 1, new CommentRequest(" edited ")).content());
    }

    @Test
    void evenCoreCannotEditSomeoneElsesComment() {
        loginAs("core@pec.edu.in", "Core");

        AcmException ex = assertThrows(AcmException.class,
                () -> commentService.updateComment(10, 1, new CommentRequest("edited")));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void executiveBodyCanDeleteAnyComment() {
        loginAs("eb@pec.edu.in", "ExecutiveBody");

        commentService.deleteComment(10, 1);

        verify(commentRepository).delete(comment);
    }

    @Test
    void implementationBodyCannotDeleteSomeoneElsesComment() {
        loginAs("ib@pec.edu.in", "ImplementationBody");

        AcmException ex = assertThrows(AcmException.class, () -> commentService.deleteComment(10, 1));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(commentRepository, never()).delete(any());
    }
}
