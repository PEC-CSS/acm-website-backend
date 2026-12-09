package com.pecacm.backend.model;

import com.pecacm.backend.enums.Branch;
import com.pecacm.backend.enums.EventStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/*
 * Body of POST /events and PUT /events/{id}. "ended" is deliberately absent: it is only set by
 * the end-event endpoints, which award XP.
 *
 * On update, the original event fields are replaced as before. The newer fields (status onwards)
 * are left unchanged when omitted, so older clients do not wipe them.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventRequest {
    private String title;
    private Branch branch;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String description;
    private String relatedLink;
    private String venue;

    private EventStatus status;
    private Integer participantCount;
    private String attendanceSheetLink;
    private List<Integer> organizerIds;
    private List<Integer> presenterIds;
    private List<Integer> subgroupIds;
}
