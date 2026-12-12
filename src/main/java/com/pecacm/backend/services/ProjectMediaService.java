package com.pecacm.backend.services;

import com.pecacm.backend.entities.Project;
import com.pecacm.backend.entities.ProjectImage;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.repository.ProjectImageRepository;
import com.pecacm.backend.repository.ProjectRepository;
import com.pecacm.backend.response.ProjectImageResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/* Images attached to a project; only the project owner can change them */
@Service
public class ProjectMediaService {

    private static final String FOLDER = "acm/projects";
    private static final int MAX_IMAGES = 10;
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private final ProjectRepository projectRepository;
    private final ProjectImageRepository projectImageRepository;
    private final ImageStorage imageStorage;
    private final TransactionTemplate transactionTemplate;

    public ProjectMediaService(ProjectRepository projectRepository, ProjectImageRepository projectImageRepository,
                               ImageStorage imageStorage, PlatformTransactionManager transactionManager) {
        this.projectRepository = projectRepository;
        this.projectImageRepository = projectImageRepository;
        this.imageStorage = imageStorage;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /* The upload runs outside the transaction, so a slow upload does not hold a DB connection */
    public ProjectImageResponse addImage(UUID projectId, MultipartFile file, boolean isCover, Integer displayOrder) {
        if (file == null || file.isEmpty() || file.getContentType() == null || !IMAGE_TYPES.contains(file.getContentType())) {
            throw new AcmException("A JPEG, PNG, WEBP or GIF image is required", HttpStatus.BAD_REQUEST);
        }
        // fail before uploading if the caller is not allowed to add the image
        transactionTemplate.executeWithoutResult(status -> checkCanAdd(findOwnedProject(projectId)));

        ImageStorage.StoredImage uploaded = imageStorage.upload(file, FOLDER);
        try {
            return transactionTemplate.execute(status -> {
                Project project = findOwnedProject(projectId);
                checkCanAdd(project);
                List<ProjectImage> images = project.getImages();
                boolean makeCover = isCover || images.stream().noneMatch(ProjectImage::isCover);
                if (makeCover) images.forEach(image -> image.setCover(false));

                ProjectImage image = projectImageRepository.save(ProjectImage.builder()
                        .project(project)
                        .imageUrl(uploaded.url())
                        .storageKey(uploaded.key())
                        .cover(makeCover)
                        .displayOrder(displayOrder != null
                                ? displayOrder
                                : images.stream().mapToInt(ProjectImage::getDisplayOrder).max().orElse(-1) + 1)
                        .build());
                images.add(image);
                return ProjectImageResponse.from(image);
            });
        } catch (RuntimeException ex) {
            imageStorage.deleteQuietly(uploaded.key());
            throw ex;
        }
    }

    public void deleteImage(UUID projectId, UUID imageId) {
        String storageKey = transactionTemplate.execute(status -> {
            List<ProjectImage> images = findOwnedProject(projectId).getImages();
            ProjectImage image = findImage(images, imageId);
            images.remove(image); // orphanRemoval deletes the row
            if (image.isCover() && !images.isEmpty()) {
                images.get(0).setCover(true);
            }
            return image.getStorageKey();
        });
        imageStorage.deleteQuietly(storageKey);
    }

    @Transactional
    public ProjectImageResponse setCover(UUID projectId, UUID imageId) {
        List<ProjectImage> images = findOwnedProject(projectId).getImages();
        ProjectImage cover = findImage(images, imageId);
        images.forEach(image -> image.setCover(image == cover));
        return ProjectImageResponse.from(cover);
    }

    private Project findOwnedProject(UUID projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new AcmException("Project not found", HttpStatus.NOT_FOUND));
        if (!ProjectService.isOwner(project)) {
            throw new AcmException("Only the owner can change project images", HttpStatus.FORBIDDEN);
        }
        return project;
    }

    private static void checkCanAdd(Project project) {
        if (project.getImages().size() >= MAX_IMAGES) {
            throw new AcmException("A project can have at most " + MAX_IMAGES + " images", HttpStatus.BAD_REQUEST);
        }
    }

    private static ProjectImage findImage(List<ProjectImage> images, UUID imageId) {
        return images.stream()
                .filter(image -> image.getId().equals(imageId))
                .findFirst()
                .orElseThrow(() -> new AcmException("Image not found for this project", HttpStatus.NOT_FOUND));
    }
}
