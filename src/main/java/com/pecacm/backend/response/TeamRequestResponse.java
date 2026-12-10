package com.pecacm.backend.response;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.HackathonTeam;
import com.pecacm.backend.entities.TeamRequest;
import com.pecacm.backend.enums.TeamRequestStatus;
import com.pecacm.backend.enums.TeamRequestType;

import java.time.LocalDateTime;

public record TeamRequestResponse(
        Integer id,
        Integer teamId,
        String teamName,
        Integer eventId,
        String eventTitle,
        UserSummary user,
        TeamRequestType type,
        TeamRequestStatus status,
        String message,
        LocalDateTime createdAt,
        LocalDateTime respondedAt
) {
    public static TeamRequestResponse from(TeamRequest request) {
        HackathonTeam team = request.getTeam();
        Event event = team.getEvent();
        return new TeamRequestResponse(
                request.getId(),
                team.getId(),
                team.getName(),
                event.getId(),
                event.getTitle(),
                UserSummary.from(request.getUser()),
                request.getType(),
                request.getStatus(),
                request.getMessage(),
                request.getCreatedAt(),
                request.getRespondedAt()
        );
    }
}
