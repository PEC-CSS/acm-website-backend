package com.pecacm.backend.controllers;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.enums.ExperienceLevel;
import com.pecacm.backend.model.SkillProfileRequest;
import com.pecacm.backend.response.SkillProfileResponse;
import com.pecacm.backend.services.SkillProfileService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/profiles")
public class SkillProfileController {

    private final SkillProfileService skillProfileService;

    public SkillProfileController(SkillProfileService skillProfileService) {
        this.skillProfileService = skillProfileService;
    }

    @PutMapping("/me")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<SkillProfileResponse> upsertMyProfile(@RequestBody SkillProfileRequest request) {
        return ResponseEntity.ok(skillProfileService.upsertMyProfile(request));
    }

    @GetMapping("/me")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<SkillProfileResponse> getMyProfile() {
        return ResponseEntity.ok(skillProfileService.getMyProfile());
    }

    @GetMapping("/{userId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<SkillProfileResponse> getProfileByUserId(@PathVariable Integer userId) {
        return ResponseEntity.ok(skillProfileService.getProfileByUserId(userId));
    }

    @GetMapping("/search")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<List<SkillProfileResponse>> searchProfiles(
            @RequestParam(required = false) List<String> skills,
            @RequestParam(required = false) ExperienceLevel experienceLevel,
            @RequestParam(required = false) Boolean lookingForTeam,
            @RequestParam(required = false) Integer excludeEventId,
            @RequestParam(required = false) Integer offset,
            @RequestParam(required = false) Integer pageSize
    ) {
        return ResponseEntity.ok(
                skillProfileService.searchProfiles(
                        skills,
                        experienceLevel,
                        lookingForTeam,
                        excludeEventId,
                        offset,
                        pageSize
                )
        );
    }
}
