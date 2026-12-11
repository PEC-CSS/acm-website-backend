package com.pecacm.backend.services;

import com.pecacm.backend.entities.SkillProfile;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.enums.ExperienceLevel;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.SkillProfileRequest;
import com.pecacm.backend.repository.SkillProfileRepository;
import com.pecacm.backend.repository.UserRepository;
import com.pecacm.backend.response.SkillProfileResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SkillProfileServiceTest {

    @Mock
    private SkillProfileRepository skillProfileRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private SkillProfileService skillProfileService;

    private final User verifiedUser = User.builder()
            .id(1)
            .name("Alice")
            .email("alice@pec.edu.in")
            .branch("CSE")
            .batch(2027)
            .verified(true)
            .build();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String email) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, null, List.of())
        );
    }

    @Test
    void upsertMyProfile_createsProfileWithNormalizedSkills() {
        loginAs(verifiedUser.getEmail());
        when(userRepository.findByEmail(verifiedUser.getEmail())).thenReturn(Optional.of(verifiedUser));
        when(skillProfileRepository.findWithUserByUserId(1)).thenReturn(Optional.empty());
        when(skillProfileRepository.saveAndFlush(any(SkillProfile.class))).thenAnswer(inv -> {
            SkillProfile p = inv.getArgument(0);
            p.setId(10);
            return p;
        });

        SkillProfileResponse response = skillProfileService.upsertMyProfile(
                new SkillProfileRequest(List.of(" ML ", "Backend"), ExperienceLevel.INTERMEDIATE, " Love building APIs ", null)
        );

        assertEquals(10, response.id());
        assertEquals(1, response.userId());
        assertEquals(List.of("ml", "backend"), response.skills());
        assertEquals("Love building APIs", response.bio());
        assertTrue(response.lookingForTeam());
    }

    @Test
    void upsertMyProfile_updatesExistingProfilePreservingLookingFlagWhenOmitted() {
        loginAs(verifiedUser.getEmail());
        SkillProfile existing = SkillProfile.builder()
                .id(10)
                .user(verifiedUser)
                .experienceLevel(ExperienceLevel.BEGINNER)
                .lookingForTeam(false)
                .skills(new LinkedHashSet<>(List.of("dsa")))
                .build();
        when(userRepository.findByEmail(verifiedUser.getEmail())).thenReturn(Optional.of(verifiedUser));
        when(skillProfileRepository.findWithUserByUserId(1)).thenReturn(Optional.of(existing));
        when(skillProfileRepository.saveAndFlush(any(SkillProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        SkillProfileResponse response = skillProfileService.upsertMyProfile(
                new SkillProfileRequest(List.of("Web Dev"), ExperienceLevel.ADVANCED, null, null)
        );

        assertEquals(ExperienceLevel.ADVANCED, response.experienceLevel());
        assertEquals(List.of("web dev"), response.skills());
        assertFalse(response.lookingForTeam());
    }

    @Test
    void upsertMyProfile_rejectsUnverifiedUser() {
        User unverified = User.builder().id(2).email("bob@pec.edu.in").verified(false).build();
        loginAs(unverified.getEmail());
        when(userRepository.findByEmail(unverified.getEmail())).thenReturn(Optional.of(unverified));

        AcmException ex = assertThrows(AcmException.class, () -> skillProfileService.upsertMyProfile(
                new SkillProfileRequest(List.of("ml"), ExperienceLevel.BEGINNER, null, true)
        ));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void getProfileByUserId_throwsNotFoundWhenMissing() {
        when(skillProfileRepository.findWithUserByUserId(99)).thenReturn(Optional.empty());

        AcmException ex = assertThrows(AcmException.class, () -> skillProfileService.getProfileByUserId(99));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void searchProfiles_mapsResultsWithoutLeakingUserEntity() {
        SkillProfile profile = SkillProfile.builder()
                .id(10)
                .user(verifiedUser)
                .experienceLevel(ExperienceLevel.INTERMEDIATE)
                .lookingForTeam(true)
                .skills(new LinkedHashSet<>(List.of("ml")))
                .build();
        when(skillProfileRepository.findAll(ArgumentMatchers.<Specification<SkillProfile>>any(), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(profile)));

        List<SkillProfileResponse> results = skillProfileService.searchProfiles(
                List.of("ML"), ExperienceLevel.INTERMEDIATE, null, 5, 0, 10
        );

        assertEquals(1, results.size());
        assertEquals("Alice", results.get(0).name());
        assertEquals(List.of("ml"), results.get(0).skills());
    }
}
