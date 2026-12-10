package com.pecacm.backend.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pecacm.backend.enums.TeamRequestStatus;
import com.pecacm.backend.enums.TeamRequestType;
import com.pecacm.backend.enums.TeamStatus;
import com.pecacm.backend.exception.ExceptionResponseHandler;
import com.pecacm.backend.model.CreateTeamRequest;
import com.pecacm.backend.model.TeamInviteRequest;
import com.pecacm.backend.response.TeamRequestResponse;
import com.pecacm.backend.response.TeamResponse;
import com.pecacm.backend.response.UserSummary;
import com.pecacm.backend.services.HackathonTeamService;
import com.pecacm.backend.services.TeamRequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class HackathonTeamControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private HackathonTeamService hackathonTeamService;
    @Mock
    private TeamRequestService teamRequestService;
    @InjectMocks
    private HackathonTeamController hackathonTeamController;

    private final TeamResponse sampleTeam = new TeamResponse(
            50, "ByteForce", 10, "PEC Hacks", LocalDateTime.now().plusDays(5),
            new UserSummary(1, "Lead", null), "AI project",
            List.of("ml", "backend"), 4, 1, 3, TeamStatus.OPEN, List.of(), LocalDateTime.now()
    );

    private final TeamRequestResponse sampleRequest = new TeamRequestResponse(
            77, 50, "ByteForce", 10, "PEC Hacks",
            new UserSummary(2, "Bob", null), TeamRequestType.INVITE,
            TeamRequestStatus.PENDING, "Join us", LocalDateTime.now(), null
    );

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(hackathonTeamController)
                .setControllerAdvice(new ExceptionResponseHandler())
                .build();
    }

    @Test
    void createTeam_returnsCreated() throws Exception {
        when(hackathonTeamService.createTeam(any())).thenReturn(sampleTeam);

        mockMvc.perform(post("/teams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateTeamRequest("ByteForce", 10, "AI project", List.of("ml", "backend"), 3)
                        )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.membersNeeded").value(3));
    }

    @Test
    void browseOpenTeams_passesFilters() throws Exception {
        when(hackathonTeamService.browseOpenTeams(10, List.of("ml"), 1, 4, 0, 20))
                .thenReturn(List.of(sampleTeam));

        mockMvc.perform(get("/teams")
                        .param("eventId", "10")
                        .param("skills", "ml")
                        .param("minOpenSpots", "1")
                        .param("maxSize", "4")
                        .param("offset", "0")
                        .param("pageSize", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("ByteForce"));
    }

    @Test
    void inviteUser_returnsCreatedRequest() throws Exception {
        when(teamRequestService.inviteUser(eq(50), any())).thenReturn(sampleRequest);

        mockMvc.perform(post("/teams/50/invites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TeamInviteRequest(2, "Join us"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("INVITE"));
    }

    @Test
    void acceptRequest_returnsAccepted() throws Exception {
        TeamRequestResponse accepted = new TeamRequestResponse(
                77, 50, "ByteForce", 10, "PEC Hacks",
                new UserSummary(2, "Bob", null), TeamRequestType.INVITE,
                TeamRequestStatus.ACCEPTED, "Join us", LocalDateTime.now(), LocalDateTime.now()
        );
        when(teamRequestService.acceptRequest(77)).thenReturn(accepted);

        mockMvc.perform(post("/teams/requests/77/accept"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
    }

    @Test
    void disbandTeam_returnsOk() throws Exception {
        mockMvc.perform(delete("/teams/50"))
                .andExpect(status().isOk());
        verify(hackathonTeamService).disbandTeam(50);
    }
}
