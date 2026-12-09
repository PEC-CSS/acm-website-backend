package com.pecacm.backend.controllers;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.ProjectRequest;
import com.pecacm.backend.response.ProjectImageResponse;
import com.pecacm.backend.response.ProjectResponse;
import com.pecacm.backend.services.ProjectMediaService;
import com.pecacm.backend.services.ProjectService;
import com.pecacm.backend.services.ProjectUpvoteService;
import jakarta.annotation.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/* Project showcase: listings, images and upvotes */
@RestController
@RequestMapping("/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectMediaService mediaService;
    private final ProjectUpvoteService upvoteService;

    public ProjectController(ProjectService projectService, ProjectMediaService mediaService, ProjectUpvoteService upvoteService) {
        this.projectService = projectService;
        this.mediaService = mediaService;
        this.upvoteService = upvoteService;
    }

    @GetMapping
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<List<ProjectResponse>> getProjects(@RequestParam @Nullable String query,
                                                             @RequestParam @Nullable Boolean openToCollaboration,
                                                             @RequestParam @Nullable String techStack,
                                                             @RequestParam @Nullable Integer ownerId,
                                                             @RequestParam @Nullable Integer offset,
                                                             @RequestParam @Nullable Integer pageSize) {
        if (offset == null) offset = 0;
        if (pageSize == null) pageSize = 20;

        if (offset < 0) throw new AcmException("offset cannot be < 0", HttpStatus.BAD_REQUEST);
        if (pageSize <= 0) throw new AcmException("pageSize must be >= 0", HttpStatus.BAD_REQUEST);

        return ResponseEntity.ok(projectService.getProjects(query, openToCollaboration, techStack, ownerId, offset, pageSize));
    }

    @GetMapping("/{projectId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<ProjectResponse> getProject(@PathVariable Integer projectId) {
        return ResponseEntity.ok(projectService.getProjectResponse(projectId));
    }

    @PostMapping
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<ProjectResponse> createProject(@RequestBody ProjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.createProject(request));
    }

    @PutMapping("/{projectId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<ProjectResponse> updateProject(@PathVariable Integer projectId, @RequestBody ProjectRequest request) {
        return ResponseEntity.ok(projectService.updateProject(projectId, request));
    }

    @DeleteMapping("/{projectId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<Void> deleteProject(@PathVariable Integer projectId) {
        projectService.deleteProject(projectId);
        return ResponseEntity.ok().build();
    }

    @PostMapping(value = "/{projectId}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<ProjectImageResponse> addImage(@PathVariable Integer projectId,
                                                         @RequestParam("file") MultipartFile file,
                                                         @RequestParam(value = "isCover", defaultValue = "false") boolean isCover,
                                                         @RequestParam(value = "displayOrder", required = false) Integer displayOrder) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mediaService.addImage(projectId, file, isCover, displayOrder));
    }

    @DeleteMapping("/{projectId}/images/{imageId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<Void> deleteImage(@PathVariable Integer projectId, @PathVariable Integer imageId) {
        mediaService.deleteImage(projectId, imageId);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{projectId}/images/{imageId}/cover")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<ProjectImageResponse> setCover(@PathVariable Integer projectId, @PathVariable Integer imageId) {
        return ResponseEntity.ok(mediaService.setCover(projectId, imageId));
    }

    @PostMapping("/{projectId}/upvote")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<ProjectResponse> upvote(@PathVariable Integer projectId) {
        return ResponseEntity.ok(upvoteService.upvote(projectId));
    }

    @DeleteMapping("/{projectId}/upvote")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<ProjectResponse> removeUpvote(@PathVariable Integer projectId) {
        return ResponseEntity.ok(upvoteService.removeUpvote(projectId));
    }
}
