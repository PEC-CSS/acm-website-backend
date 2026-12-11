package com.pecacm.backend.services;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.SkillProfile;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.enums.ExperienceLevel;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.SkillProfileRequest;
import com.pecacm.backend.repository.SkillProfileRepository;
import com.pecacm.backend.repository.SkillProfileSpecifications;
import com.pecacm.backend.repository.UserRepository;
import com.pecacm.backend.response.SkillProfileResponse;
import com.pecacm.backend.util.SecurityUtils;
import com.pecacm.backend.util.TeamMatchingUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class SkillProfileService {

    static final int MAX_BIO_LENGTH = 500;

    private final SkillProfileRepository skillProfileRepository;
    private final UserRepository userRepository;

    public SkillProfileService(SkillProfileRepository skillProfileRepository, UserRepository userRepository) {
        this.skillProfileRepository = skillProfileRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public SkillProfileResponse upsertMyProfile(SkillProfileRequest request) {
        if (request == null) {
            throw new AcmException("Skill profile payload is required", HttpStatus.BAD_REQUEST);
        }
        User user = TeamMatchingUtils.requireVerifiedUser(userRepository, SecurityUtils.currentEmail());

        if (request.experienceLevel() == null) {
            throw new AcmException("experienceLevel is required", HttpStatus.BAD_REQUEST);
        }
        Set<String> skills = TeamMatchingUtils.normalizeSkills(request.skills(), true, "skills");
        String bio = TeamMatchingUtils.optionalText(request.bio(), MAX_BIO_LENGTH, "bio");

        SkillProfile profile = skillProfileRepository.findWithUserByUserId(user.getId())
                .orElseGet(() -> SkillProfile.builder().user(user).build());

        profile.setExperienceLevel(request.experienceLevel());
        profile.setBio(bio);
        profile.getSkills().clear();
        profile.getSkills().addAll(skills);
        if (request.lookingForTeam() != null) {
            profile.setLookingForTeam(request.lookingForTeam());
        } else if (profile.getId() == null) {
            profile.setLookingForTeam(true);
        }

        return SkillProfileResponse.from(skillProfileRepository.saveAndFlush(profile));
    }

    @Transactional(readOnly = true)
    public SkillProfileResponse getMyProfile() {
        return skillProfileRepository.findWithUserByUserEmail(SecurityUtils.currentEmail())
                .map(SkillProfileResponse::from)
                .orElseThrow(() -> new AcmException(ErrorConstants.SKILL_PROFILE_NOT_FOUND, HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public SkillProfileResponse getProfileByUserId(Integer userId) {
        return skillProfileRepository.findWithUserByUserId(userId)
                .map(SkillProfileResponse::from)
                .orElseThrow(() -> new AcmException(ErrorConstants.SKILL_PROFILE_NOT_FOUND, HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public List<SkillProfileResponse> searchProfiles(
            List<String> rawSkills,
            ExperienceLevel experienceLevel,
            Boolean lookingForTeam,
            Integer excludeEventId,
            Integer offset,
            Integer pageSize
    ) {
        Set<String> skills = TeamMatchingUtils.normalizeSkillFilter(rawSkills);
        Boolean resolvedLookingForTeam = lookingForTeam != null ? lookingForTeam : Boolean.TRUE;
        PageRequest pageRequest = TeamMatchingUtils.pageRequest(
                offset,
                pageSize,
                Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.desc("id"))
        );

        return skillProfileRepository.findAll(
                        SkillProfileSpecifications.withFilters(
                                skills,
                                experienceLevel,
                                resolvedLookingForTeam,
                                excludeEventId
                        ),
                        pageRequest
                ).stream()
                .map(SkillProfileResponse::from)
                .toList();
    }
}
