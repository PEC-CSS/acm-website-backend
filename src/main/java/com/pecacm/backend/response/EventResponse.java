package com.pecacm.backend.response;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.enums.Branch;
import com.pecacm.backend.enums.EventStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "eventType")
@JsonSubTypes({
        @JsonSubTypes.Type(value = IndividualEventResponse.class, name = "INDIVIDUAL"),
        @JsonSubTypes.Type(value = TeamEventResponse.class, name = "TEAM")
})
public abstract class EventResponse {
    private Integer id;
    private String title;
    private Branch branch;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String description;
    private String relatedLink;
    private String venue;
    private boolean ended;
    private EventStatus status;
    private Integer participantCount;
    private String attendanceSheetLink;
    private String coverImageUrl;
    private List<EventImageResponse> images;
    private List<EventResourceResponse> resources;
    private List<SubgroupResponse> subgroups;
    private List<UserSummary> organizers;
    private List<UserSummary> presenters;
    private TemplateResponse template;
    private boolean mailing;

    @JsonIgnore
    private LocalDateTime mailingStartedAt;

    public static EventResponse from(Event event, boolean includeAttendanceSheet) {
        EventResponse response = event instanceof TeamEvent
                ? new TeamEventResponse()
                : new IndividualEventResponse();
        response.setId(event.getId());
        response.setTitle(event.getTitle());
        response.setBranch(event.getBranch());
        response.setStartDate(event.getStartDate());
        response.setEndDate(event.getEndDate());
        response.setDescription(event.getDescription());
        response.setRelatedLink(event.getRelatedLink());
        response.setVenue(event.getVenue());
        response.setEnded(event.isEnded());
        response.setStatus(event.getEffectiveStatus());
        response.setParticipantCount(event.getParticipantCount());
        response.setAttendanceSheetLink(includeAttendanceSheet ? event.getAttendanceSheetLink() : null);
        response.setCoverImageUrl(event.getImages().stream()
                .filter(image -> image.isCover())
                .map(image -> image.getImageUrl())
                .findFirst().orElse(null));
        response.setImages(event.getImages().stream().map(EventImageResponse::from).toList());
        response.setResources(event.getResources().stream().map(EventResourceResponse::from).toList());
        response.setSubgroups(event.getSubgroups().stream().map(SubgroupResponse::from).toList());
        response.setOrganizers(event.getOrganizers().stream().map(UserSummary::from).toList());
        response.setPresenters(event.getPresenters().stream().map(UserSummary::from).toList());
        if (event.getTemplate() != null) {
            response.setTemplate(TemplateResponse.builder()
                    .id(event.getTemplate().getId())
                    .templateName(event.getTemplate().getTemplateName())
                    .templatePdfPath(event.getTemplate().getTemplatePdfPath())
                    .build());
        }
        response.setMailing(event.isMailing());
        response.setMailingStartedAt(event.getMailingStartedAt());
        if (response instanceof TeamEventResponse teamResponse) {
            teamResponse.setTeamSize(event.getTeamSize());
        }
        return response;
    }
}
