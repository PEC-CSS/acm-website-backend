package com.pecacm.backend.services;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.EventImage;
import com.pecacm.backend.entities.EventResource;
import com.pecacm.backend.enums.ResourceType;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.EventResourceRequest;
import com.pecacm.backend.repository.EventImageRepository;
import com.pecacm.backend.repository.EventRepository;
import com.pecacm.backend.response.EventImageResponse;
import com.pecacm.backend.response.EventResourceResponse;
import com.pecacm.backend.util.RequestUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

/* Images and resources attached to an event */
@Service
public class EventMediaService {

    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private final EventRepository eventRepository;
    private final EventImageRepository eventImageRepository;
    private final CloudinaryService cloudinaryService;
    private final TransactionTemplate transactionTemplate;

    public EventMediaService(EventRepository eventRepository, EventImageRepository eventImageRepository,
                             CloudinaryService cloudinaryService, PlatformTransactionManager transactionManager) {
        this.eventRepository = eventRepository;
        this.eventImageRepository = eventImageRepository;
        this.cloudinaryService = cloudinaryService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /* The upload runs outside the transaction, so a slow Cloudinary call does not hold a DB connection */
    public EventImageResponse addImage(Integer eventId, MultipartFile file, boolean isCover, Integer displayOrder) {
        if (file == null || file.isEmpty() || file.getContentType() == null || !IMAGE_TYPES.contains(file.getContentType())) {
            throw new AcmException("A JPEG, PNG, WEBP or GIF image is required", HttpStatus.BAD_REQUEST);
        }
        if (!eventRepository.existsById(eventId)) {
            throw eventNotFound();
        }

        CloudinaryService.UploadedImage uploaded = cloudinaryService.upload(file);
        try {
            return transactionTemplate.execute(status -> {
                Event event = findEvent(eventId);
                List<EventImage> images = event.getImages();
                boolean makeCover = isCover || images.stream().noneMatch(EventImage::isCover);
                if (makeCover) images.forEach(image -> image.setCover(false));

                EventImage image = eventImageRepository.save(EventImage.builder()
                        .event(event)
                        .imageUrl(uploaded.url())
                        .publicId(uploaded.publicId())
                        .cover(makeCover)
                        .displayOrder(displayOrder != null
                                ? displayOrder
                                : images.stream().mapToInt(EventImage::getDisplayOrder).max().orElse(-1) + 1)
                        .build());
                images.add(image);
                return EventImageResponse.from(image);
            });
        } catch (RuntimeException ex) {
            cloudinaryService.deleteQuietly(uploaded.publicId());
            throw ex;
        }
    }

    public void deleteImage(Integer eventId, Integer imageId) {
        String publicId = transactionTemplate.execute(status -> {
            List<EventImage> images = findEvent(eventId).getImages();
            EventImage image = findImage(images, imageId);
            images.remove(image); // orphanRemoval deletes the row
            if (image.isCover() && !images.isEmpty()) {
                images.get(0).setCover(true);
            }
            return image.getPublicId();
        });
        cloudinaryService.deleteQuietly(publicId);
    }

    @Transactional
    public EventImageResponse setCover(Integer eventId, Integer imageId) {
        List<EventImage> images = findEvent(eventId).getImages();
        EventImage cover = findImage(images, imageId);
        images.forEach(image -> image.setCover(image == cover));
        return EventImageResponse.from(cover);
    }

    @Transactional
    public EventResourceResponse addResource(Integer eventId, EventResourceRequest request) {
        Event event = findEvent(eventId);
        EventResource resource = EventResource.builder()
                .event(event)
                .title(RequestUtils.requireText(request.title(), "title"))
                .url(RequestUtils.requireHttpUrl(request.url(), "url"))
                .type(request.type() == null ? ResourceType.OTHER : request.type())
                .build();
        event.getResources().add(resource);
        eventRepository.flush(); // assigns the generated id through the cascade
        return EventResourceResponse.from(resource);
    }

    private Event findEvent(Integer eventId) {
        return eventRepository.findById(eventId).orElseThrow(EventMediaService::eventNotFound);
    }

    private static AcmException eventNotFound() {
        return new AcmException("Event not found", HttpStatus.NOT_FOUND);
    }

    private static EventImage findImage(List<EventImage> images, Integer imageId) {
        return images.stream()
                .filter(image -> image.getId().equals(imageId))
                .findFirst()
                .orElseThrow(() -> new AcmException("Image not found for this event", HttpStatus.NOT_FOUND));
    }
}
