package com.pecacm.backend.response;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.EventImage;
import com.pecacm.backend.enums.Branch;
import com.pecacm.backend.enums.EventStatus;

import java.time.LocalDateTime;
import java.util.List;

/* A superset of the fields the event endpoints returned before */
public record EventResponse(
        Integer id,
        String title,
        Branch branch,
        LocalDateTime startDate,
        LocalDateTime endDate,
        String description,
        String relatedLink,
        String venue,
        boolean ended,
        EventStatus status,
        Integer participantCount,
        String attendanceSheetLink,
        String coverImageUrl,
        List<EventImageResponse> images,
        List<EventResourceResponse> resources,
        List<SubgroupResponse> subgroups,
        List<UserSummary> organizers,
        List<UserSummary> presenters
) {
    /*
     * Must be called inside a transaction, since the collections are lazy.
     * The attendance sheet holds student data, so it is only included for EB and above.
     */
    public static EventResponse from(Event event, boolean includeAttendanceSheet) {
        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getBranch(),
                event.getStartDate(),
                event.getEndDate(),
                event.getDescription(),
                event.getRelatedLink(),
                event.getVenue(),
                event.isEnded(),
                event.getEffectiveStatus(),
                event.getParticipantCount(),
                includeAttendanceSheet ? event.getAttendanceSheetLink() : null,
                event.getImages().stream().filter(EventImage::isCover).map(EventImage::getImageUrl).findFirst().orElse(null),
                event.getImages().stream().map(EventImageResponse::from).toList(),
                event.getResources().stream().map(EventResourceResponse::from).toList(),
                event.getSubgroups().stream().map(SubgroupResponse::from).toList(),
                event.getOrganizers().stream().map(UserSummary::from).toList(),
                event.getPresenters().stream().map(UserSummary::from).toList()
        );
    }
}
