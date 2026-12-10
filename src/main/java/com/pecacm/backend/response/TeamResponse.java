package com.pecacm.backend.response;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.HackathonTeam;
import com.pecacm.backend.entities.TeamMember;
import com.pecacm.backend.enums.TeamStatus;

import java.time.LocalDateTime;
import java.util.List;

public record TeamResponse(
        Integer id,
        String name,
        Integer eventId,
        String eventTitle,
        LocalDateTime eventStartDate,
        UserSummary lead,
        String description,
        List<String> neededSkills,
        Integer maxSize,
        Integer currentSize,
        Integer membersNeeded,
        TeamStatus status,
        List<TeamMemberResponse> members,
        LocalDateTime createdAt
) {
    public static TeamResponse from(HackathonTeam team, List<TeamMember> teamMembers) {
        Event event = team.getEvent();
        Integer leadId = team.getLead().getId();
        List<TeamMemberResponse> memberResponses = teamMembers.stream()
                .map(member -> TeamMemberResponse.from(member, leadId))
                .toList();
        int currentSize = memberResponses.size();
        int remaining = Math.max(0, team.getMaxSize() - currentSize);

        return new TeamResponse(
                team.getId(),
                team.getName(),
                event.getId(),
                event.getTitle(),
                event.getStartDate(),
                UserSummary.from(team.getLead()),
                team.getDescription(),
                List.copyOf(team.getNeededSkills()),
                team.getMaxSize(),
                currentSize,
                remaining,
                team.getStatus(),
                memberResponses,
                team.getCreatedAt()
        );
    }
}
