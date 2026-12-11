package com.pecacm.backend.response;

import com.pecacm.backend.entities.SkillProfile;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.enums.ExperienceLevel;

import java.time.LocalDateTime;
import java.util.List;

public record SkillProfileResponse(
        Integer id,
        Integer userId,
        String name,
        String dp,
        String branch,
        Integer batch,
        List<String> skills,
        ExperienceLevel experienceLevel,
        String bio,
        Boolean lookingForTeam,
        LocalDateTime updatedAt
) {
    public static SkillProfileResponse from(SkillProfile profile) {
        User user = profile.getUser();
        return new SkillProfileResponse(
                profile.getId(),
                user.getId(),
                user.getName(),
                user.getDp(),
                user.getBranch(),
                user.getBatch(),
                List.copyOf(profile.getSkills()),
                profile.getExperienceLevel(),
                profile.getBio(),
                profile.getLookingForTeam(),
                profile.getUpdatedAt()
        );
    }
}
