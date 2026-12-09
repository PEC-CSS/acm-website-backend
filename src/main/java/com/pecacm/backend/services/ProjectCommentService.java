package com.pecacm.backend.services;

import com.pecacm.backend.entities.Project;
import com.pecacm.backend.entities.ProjectComment;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.CommentRequest;
import com.pecacm.backend.repository.ProjectCommentRepository;
import com.pecacm.backend.repository.ProjectRepository;
import com.pecacm.backend.response.ProjectCommentResponse;
import com.pecacm.backend.util.RequestUtils;
import com.pecacm.backend.util.SecurityUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectCommentService {

    static final int MAX_LENGTH = 2000;

    private final ProjectCommentRepository commentRepository;
    private final ProjectRepository projectRepository;
    private final UserService userService;

    public ProjectCommentService(ProjectCommentRepository commentRepository, ProjectRepository projectRepository, UserService userService) {
        this.commentRepository = commentRepository;
        this.projectRepository = projectRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<ProjectCommentResponse> getComments(Integer projectId, PageRequest pageRequest) {
        if (!projectRepository.existsById(projectId)) {
            throw new AcmException("Project not found", HttpStatus.NOT_FOUND);
        }
        return commentRepository.findByProjectIdOrderByCreatedAtAscIdAsc(projectId, pageRequest)
                .stream().map(ProjectCommentResponse::from).toList();
    }

    @Transactional
    public ProjectCommentResponse addComment(Integer projectId, CommentRequest request) {
        String content = validContent(request);
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new AcmException("Project not found", HttpStatus.NOT_FOUND));
        ProjectComment comment = ProjectComment.builder()
                .project(project)
                .user(userService.getUserByEmail(SecurityUtils.currentEmail()))
                .content(content)
                .build();
        return ProjectCommentResponse.from(commentRepository.saveAndFlush(comment));
    }

    @Transactional
    public ProjectCommentResponse updateComment(Integer projectId, Integer commentId, CommentRequest request) {
        ProjectComment comment = findComment(projectId, commentId);
        if (!isOwner(comment)) {
            throw new AcmException("Only the author can edit a comment", HttpStatus.FORBIDDEN);
        }
        comment.setContent(validContent(request));
        return ProjectCommentResponse.from(commentRepository.saveAndFlush(comment));
    }

    @Transactional
    public void deleteComment(Integer projectId, Integer commentId) {
        ProjectComment comment = findComment(projectId, commentId);
        if (!isOwner(comment) && !SecurityUtils.isEbOrAbove()) {
            throw new AcmException("You cannot delete this comment", HttpStatus.FORBIDDEN);
        }
        commentRepository.delete(comment);
    }

    private ProjectComment findComment(Integer projectId, Integer commentId) {
        return commentRepository.findByIdAndProjectId(commentId, projectId)
                .orElseThrow(() -> new AcmException("Comment not found", HttpStatus.NOT_FOUND));
    }

    private static boolean isOwner(ProjectComment comment) {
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
