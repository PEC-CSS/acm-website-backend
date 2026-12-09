package com.pecacm.backend.services;

import com.pecacm.backend.entities.Project;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.ProjectRequest;
import com.pecacm.backend.repository.ProjectImageRepository;
import com.pecacm.backend.repository.ProjectRepository;
import com.pecacm.backend.repository.ProjectReviewRepository;
import com.pecacm.backend.repository.ProjectUpvoteRepository;
import com.pecacm.backend.response.ProjectResponse;
import com.pecacm.backend.util.RequestUtils;
import com.pecacm.backend.util.SecurityUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProjectService {

    static final int MAX_TECH_STACK = 20;
    static final int MAX_TECH_LENGTH = 50;
    private static final char LIKE_ESCAPE = '\\';

    private final ProjectRepository projectRepository;
    private final ProjectImageRepository projectImageRepository;
    private final ProjectReviewRepository reviewRepository;
    private final ProjectUpvoteRepository upvoteRepository;
    private final UserService userService;
    private final CloudinaryService cloudinaryService;

    public ProjectService(ProjectRepository projectRepository, ProjectImageRepository projectImageRepository,
                          ProjectReviewRepository reviewRepository, ProjectUpvoteRepository upvoteRepository,
                          UserService userService, CloudinaryService cloudinaryService) {
        this.projectRepository = projectRepository;
        this.projectImageRepository = projectImageRepository;
        this.reviewRepository = reviewRepository;
        this.upvoteRepository = upvoteRepository;
        this.userService = userService;
        this.cloudinaryService = cloudinaryService;
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjects(String search, Boolean openToCollaboration, String techStack, Integer ownerId, Integer offset, Integer pageSize) {
        Specification<Project> spec = Specification.where(null);
        if (search != null && !search.isBlank()) {
            String pattern = "%" + escapeLike(search.trim().toLowerCase()) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("title")), pattern, LIKE_ESCAPE),
                    cb.like(cb.lower(root.get("description")), pattern, LIKE_ESCAPE)));
        }
        if (openToCollaboration != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("openToCollaboration"), openToCollaboration));
        }
        if (techStack != null && !techStack.isBlank()) {
            String tech = techStack.trim().toLowerCase();
            spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.join("techStack")), tech));
        }
        if (ownerId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("owner").get("id"), ownerId));
        }
        PageRequest page = PageRequest.of(offset, pageSize, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        User current = currentUser();
        return projectRepository.findAll(spec, page).stream().map(project -> toResponse(project, current)).toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProjectResponse(Integer projectId) {
        return toResponse(findProject(projectId), currentUser());
    }

    @Transactional
    public ProjectResponse createProject(ProjectRequest request) {
        User owner = currentUser();
        Project project = Project.builder().owner(owner).build();
        applyRequest(project, request);
        return toResponse(projectRepository.save(project), owner);
    }

    @Transactional
    public ProjectResponse updateProject(Integer projectId, ProjectRequest request) {
        Project project = findProject(projectId);
        if (!isOwner(project)) {
            throw new AcmException("Only the owner can edit a project", HttpStatus.FORBIDDEN);
        }
        applyRequest(project, request);
        return toResponse(projectRepository.save(project), currentUser());
    }

    /* Not @Transactional: constraint violations must surface inside the try block */
    public void deleteProject(Integer projectId) {
        Project project = findProject(projectId);
        if (!isOwner(project) && !SecurityUtils.isEbOrAbove()) {
            throw new AcmException("You cannot delete this project", HttpStatus.FORBIDDEN);
        }
        List<String> imagePublicIds = projectImageRepository.findPublicIdsByProjectId(projectId);
        try {
            projectRepository.deleteById(projectId);
        } catch (Exception ex) {
            throw new AcmException("Project cannot be deleted, projectId=" + projectId, HttpStatus.BAD_REQUEST);
        }
        imagePublicIds.forEach(cloudinaryService::deleteQuietly);
    }

    public Project findProject(Integer projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new AcmException("Project not found", HttpStatus.NOT_FOUND));
    }

    public User currentUser() {
        return userService.getUserByEmail(SecurityUtils.currentEmail());
    }

    public static boolean isOwner(Project project) {
        return project.getOwner().getEmail().equals(SecurityUtils.currentEmail());
    }

    public ProjectResponse toResponse(Project project, User current) {
        return ProjectResponse.from(project,
                upvoteRepository.countByProjectId(project.getId()),
                upvoteRepository.existsByProjectIdAndUserId(project.getId(), current.getId()),
                reviewRepository.findAverageRating(project.getId()),
                reviewRepository.countByProjectId(project.getId()));
    }

    private void applyRequest(Project project, ProjectRequest request) {
        project.setTitle(RequestUtils.requireText(request.title(), "title"));
        project.setDescription(request.description());
        project.setRepoUrl(optionalUrl(request.repoUrl(), "repoUrl"));
        project.setDemoUrl(optionalUrl(request.demoUrl(), "demoUrl"));
        project.setOpenToCollaboration(Boolean.TRUE.equals(request.openToCollaboration()));
        project.getTechStack().clear();
        project.getTechStack().addAll(validTechStack(request.techStack()));
    }

    /* Makes user input match literally inside a LIKE pattern */
    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /* An empty string clears the link */
    private static String optionalUrl(String value, String field) {
        return value == null || value.isBlank() ? null : RequestUtils.requireHttpUrl(value, field);
    }

    private static Set<String> validTechStack(List<String> techStack) {
        Set<String> result = new LinkedHashSet<>();
        Set<String> seen = new HashSet<>(); // duplicates are detected ignoring case
        if (techStack == null) return result;
        for (String tech : techStack) {
            String name = RequestUtils.requireText(tech, "techStack entry");
            if (name.length() > MAX_TECH_LENGTH) {
                throw new AcmException("techStack entries cannot exceed " + MAX_TECH_LENGTH + " characters", HttpStatus.BAD_REQUEST);
            }
            if (seen.add(name.toLowerCase())) result.add(name);
        }
        if (result.size() > MAX_TECH_STACK) {
            throw new AcmException("techStack cannot have more than " + MAX_TECH_STACK + " entries", HttpStatus.BAD_REQUEST);
        }
        return result;
    }
}
