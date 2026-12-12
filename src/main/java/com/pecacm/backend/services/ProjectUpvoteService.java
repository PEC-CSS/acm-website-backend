package com.pecacm.backend.services;

import com.pecacm.backend.entities.Project;
import com.pecacm.backend.entities.ProjectUpvote;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.repository.ProjectRepository;
import com.pecacm.backend.repository.ProjectUpvoteRepository;
import com.pecacm.backend.response.ProjectResponse;
import com.pecacm.backend.util.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
public class ProjectUpvoteService {

    private final ProjectUpvoteRepository upvoteRepository;
    private final ProjectRepository projectRepository;
    private final ProjectService projectService;
    private final UserService userService;

    public ProjectUpvoteService(ProjectUpvoteRepository upvoteRepository, ProjectRepository projectRepository,
                                ProjectService projectService, UserService userService) {
        this.upvoteRepository = upvoteRepository;
        this.projectRepository = projectRepository;
        this.projectService = projectService;
        this.userService = userService;
    }

    @Transactional
    public ProjectResponse upvote(UUID projectId) {
        Project project = findProject(projectId);
        User user = userService.getUserByEmail(SecurityUtils.currentEmail());
        if (upvoteRepository.existsByProjectIdAndUserId(projectId, user.getId())) {
            throw new AcmException("You have already upvoted this project", HttpStatus.CONFLICT);
        }
        upvoteRepository.saveAndFlush(ProjectUpvote.builder().project(project).user(user).build());
        return projectService.toResponse(project, user);
    }

    @Transactional
    public ProjectResponse removeUpvote(UUID projectId) {
        Project project = findProject(projectId);
        User user = userService.getUserByEmail(SecurityUtils.currentEmail());
        ProjectUpvote upvote = upvoteRepository.findByProjectIdAndUserId(projectId, user.getId())
                .orElseThrow(() -> new AcmException("You have not upvoted this project", HttpStatus.NOT_FOUND));
        upvoteRepository.delete(upvote);
        upvoteRepository.flush();
        return projectService.toResponse(project, user);
    }

    private Project findProject(UUID projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new AcmException("Project not found", HttpStatus.NOT_FOUND));
    }
}
