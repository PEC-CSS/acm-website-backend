package com.pecacm.backend.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pecacm.backend.enums.ExperienceLevel;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.exception.ExceptionResponseHandler;
import com.pecacm.backend.model.SkillProfileRequest;
import com.pecacm.backend.response.SkillProfileResponse;
import com.pecacm.backend.services.SkillProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SkillProfileControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private SkillProfileService skillProfileService;

    @InjectMocks
    private SkillProfileController skillProfileController;

    private final SkillProfileResponse sampleProfile = new SkillProfileResponse(
            1, 10, "Alice", null, "CSE", 2027,
            List.of("ml", "backend"), ExperienceLevel.INTERMEDIATE,
            "Enjoy hackathons", true, LocalDateTime.now()
    );

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(skillProfileController)
                .setControllerAdvice(new ExceptionResponseHandler())
                .build();
    }

    @Test
    void upsertMyProfile_returnsUpdatedProfile() throws Exception {
        when(skillProfileService.upsertMyProfile(any())).thenReturn(sampleProfile);

        mockMvc.perform(put("/profiles/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SkillProfileRequest(List.of("ml", "backend"), ExperienceLevel.INTERMEDIATE, "Enjoy hackathons", true)
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(10))
                .andExpect(jsonPath("$.experienceLevel").value("INTERMEDIATE"));
    }

    @Test
    void getMyProfile_propagatesNotFound() throws Exception {
        when(skillProfileService.getMyProfile()).thenThrow(new AcmException("Skill profile not found", HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/profiles/me"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Skill profile not found"));
    }

    @Test
    void searchProfiles_forwardsQueryFilters() throws Exception {
        when(skillProfileService.searchProfiles(List.of("ml"), ExperienceLevel.INTERMEDIATE, true, 5, 0, 10))
                .thenReturn(List.of(sampleProfile));

        mockMvc.perform(get("/profiles/search")
                        .param("skills", "ml")
                        .param("experienceLevel", "INTERMEDIATE")
                        .param("lookingForTeam", "true")
                        .param("excludeEventId", "5")
                        .param("offset", "0")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Alice"));
    }
}
