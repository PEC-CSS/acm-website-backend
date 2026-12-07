package com.pecacm.backend.services;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.EventComment;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.CommentRequest;
import com.pecacm.backend.repository.EventCommentRepository;
import com.pecacm.backend.repository.EventRepository;
import com.pecacm.backend.response.CommentResponse;
import com.pecacm.backend.util.RequestUtils;
import com.pecacm.backend.util.SecurityUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EventCommentService {

    static final int MAX_LENGTH = 2000;

    private final EventCommentRepository commentRepository;
    private final EventRepository eventRepository;
    private final UserService userService;

    public EventCommentService(EventCommentRepository commentRepository, EventRepository eventRepository, UserService userService) {
        this.commentRepository = commentRepository;
        this.eventRepository = eventRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getComments(Integer eventId, PageRequest pageRequest) {
        if (!eventRepository.existsById(eventId)) {
            throw new AcmException("Event not found", HttpStatus.NOT_FOUND);
        }
        return commentRepository.findByEventIdOrderByCreatedAtAscIdAsc(eventId, pageRequest)
                .stream().map(CommentResponse::from).toList();
    }

    @Transactional
    public CommentResponse addComment(Integer eventId, CommentRequest request) {
        String content = validContent(request);
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new AcmException("Event not found", HttpStatus.NOT_FOUND));
        EventComment comment = EventComment.builder()
                .event(event)
                .user(userService.getUserByEmail(SecurityUtils.currentEmail()))
                .content(content)
                .build();
        return CommentResponse.from(commentRepository.saveAndFlush(comment));
    }

    @Transactional
    public CommentResponse updateComment(Integer eventId, Integer commentId, CommentRequest request) {
        EventComment comment = findComment(eventId, commentId);
        if (!isOwner(comment)) {
            throw new AcmException("Only the author can edit a comment", HttpStatus.FORBIDDEN);
        }
        comment.setContent(validContent(request));
        return CommentResponse.from(commentRepository.saveAndFlush(comment));
    }

    @Transactional
    public void deleteComment(Integer eventId, Integer commentId) {
        EventComment comment = findComment(eventId, commentId);
        if (!isOwner(comment) && !SecurityUtils.isEbOrAbove()) {
            throw new AcmException("You cannot delete this comment", HttpStatus.FORBIDDEN);
        }
        commentRepository.delete(comment);
    }

    private EventComment findComment(Integer eventId, Integer commentId) {
        return commentRepository.findByIdAndEventId(commentId, eventId)
                .orElseThrow(() -> new AcmException("Comment not found", HttpStatus.NOT_FOUND));
    }

    private static boolean isOwner(EventComment comment) {
        return comment.getUser().getEmail().equals(SecurityUtils.currentEmail());
    }

    private static String validContent(CommentRequest request) {
        String content = RequestUtils.requireText(request.content(), "content");
        if (content.length() > MAX_LENGTH) {
            throw new AcmException("content cannot exceed " + MAX_LENGTH + " characters", HttpStatus.BAD_REQUEST);
        }
        return content;
    }
}
