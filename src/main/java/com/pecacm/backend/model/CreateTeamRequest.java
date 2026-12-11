package com.pecacm.backend.model;

import java.util.List;

public record CreateTeamRequest(
        String name,
        Integer eventId,
        String description,
        List<String> neededSkills,
        Integer membersNeeded
) {
}
