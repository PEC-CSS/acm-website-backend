package com.pecacm.backend.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.enums.Branch;
import com.pecacm.backend.enums.EventStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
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
        @JsonSubTypes.Type(value = IndividualEventRequest.class, name = "INDIVIDUAL"),
        @JsonSubTypes.Type(value = TeamEventRequest.class, name = "TEAM")
})
public abstract class EventRequest {
    @NotBlank(message = ErrorConstants.EVENT_TITLE_REQUIRED)
    private String title;
    private Branch branch;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    @NotBlank(message = ErrorConstants.EVENT_DESCRIPTION_REQUIRED)
    private String description;
    private String relatedLink;
    private String venue;
    private EventStatus status;
    private Integer participantCount;
    private String attendanceSheetLink;
    private List<Integer> organizerIds;
    private List<Integer> presenterIds;
    private List<Integer> subgroupIds;
    private boolean ended;
    private boolean mailing;

    @AssertTrue(message = ErrorConstants.EVENT_END_AFTER_START)
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || endDate.isAfter(startDate);
    }
}
