package com.pecacm.backend.model;

import com.pecacm.backend.enums.ExperienceLevel;

import java.util.List;

public record SkillProfileRequest(
        List<String> skills,
        ExperienceLevel experienceLevel,
        String bio,
        Boolean lookingForTeam
) {
}
