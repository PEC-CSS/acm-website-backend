package com.pecacm.backend.model;

import com.pecacm.backend.enums.TeamStatus;

import java.util.List;

public record UpdateTeamRequest(
        String name,
        String description,
        List<String> neededSkills,
        Integer membersNeeded,
        TeamStatus status
) {
}
