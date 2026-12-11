package com.pecacm.backend.response;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.pecacm.backend.enums.Branch;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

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
    private TemplateResponse template;
    private boolean mailing;
    private LocalDateTime mailingStartedAt;
}
