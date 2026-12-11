package com.pecacm.backend.services;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.HackathonTeam;
import com.pecacm.backend.entities.TeamMember;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.enums.EventStatus;
import com.pecacm.backend.enums.TeamStatus;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.CreateTeamRequest;
import com.pecacm.backend.model.UpdateTeamRequest;
import com.pecacm.backend.repository.EventRepository;
import com.pecacm.backend.repository.HackathonTeamRepository;
import com.pecacm.backend.repository.TeamMemberRepository;
import com.pecacm.backend.repository.TeamRequestRepository;
import com.pecacm.backend.repository.UserRepository;
import com.pecacm.backend.response.TeamResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HackathonTeamServiceTest {

    @Mock
    private HackathonTeamRepository hackathonTeamRepository;
    @Mock
    private TeamMemberRepository teamMemberRepository;
    @Mock
    private TeamRequestRepository teamRequestRepository;
    @Mock
    private EventRepository eventRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private HackathonTeamService hackathonTeamService;

    private final User lead = User.builder()
            .id(1).name("Lead").email("lead@pec.edu.in").verified(true).build();
    private final User member = User.builder()
            .id(2).name("Member").email("member@pec.edu.in").verified(true).build();
    private final Event upcomingEvent = Event.builder()
            .id(10)
            .title("PEC Hacks")
            .startDate(LocalDateTime.now().plusDays(5))
            .ended(false)
            .status(EventStatus.UPCOMING)
            .build();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(User user) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of())
        );
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
    }

    @Test
    void createTeam_succeedsForUpcomingHackathon() {
        loginAs(lead);
        when(eventRepository.findById(10)).thenReturn(Optional.of(upcomingEvent));
        when(teamMemberRepository.existsByEventIdAndUserId(10, 1)).thenReturn(false);
        when(hackathonTeamRepository.existsByEventIdAndNameIgnoreCase(10, "ByteForce")).thenReturn(false);
        when(hackathonTeamRepository.saveAndFlush(any(HackathonTeam.class))).thenAnswer(inv -> {
            HackathonTeam t = inv.getArgument(0);
            t.setId(50);
            return t;
        });
        when(teamMemberRepository.saveAndFlush(any(TeamMember.class))).thenAnswer(inv -> inv.getArgument(0));

        TeamResponse response = hackathonTeamService.createTeam(
                new CreateTeamRequest("ByteForce", 10, "Building AI tools", List.of("ML", "Backend"), 3)
        );

        assertEquals(50, response.id());
        assertEquals(4, response.maxSize());
        assertEquals(1, response.currentSize());
        assertEquals(3, response.membersNeeded());
        assertEquals(TeamStatus.OPEN, response.status());
        assertEquals(List.of("ml", "backend"), response.neededSkills());
    }

    @Test
    void createTeam_rejectsWhenHackathonAlreadyStarted() {
        loginAs(lead);
        Event started = Event.builder()
                .id(11).title("Started").startDate(LocalDateTime.now().minusHours(1)).ended(false).build();
        when(eventRepository.findById(11)).thenReturn(Optional.of(started));

        AcmException ex = assertThrows(AcmException.class, () -> hackathonTeamService.createTeam(
                new CreateTeamRequest("ByteForce", 11, null, List.of("ml"), 2)
        ));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void createTeam_rejectsWhenUserAlreadyInHackathonTeam() {
        loginAs(lead);
        when(eventRepository.findById(10)).thenReturn(Optional.of(upcomingEvent));
        when(teamMemberRepository.existsByEventIdAndUserId(10, 1)).thenReturn(true);

        AcmException ex = assertThrows(AcmException.class, () -> hackathonTeamService.createTeam(
                new CreateTeamRequest("ByteForce", 10, null, List.of("ml"), 2)
        ));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void updateTeam_rejectsNonLead() {
        loginAs(member);
        HackathonTeam team = HackathonTeam.builder()
                .id(50).name("ByteForce").event(upcomingEvent).lead(lead).maxSize(4)
                .neededSkills(new LinkedHashSet<>(List.of("ml"))).status(TeamStatus.OPEN).build();
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(team));

        AcmException ex = assertThrows(AcmException.class, () -> hackathonTeamService.updateTeam(
                50, new UpdateTeamRequest("Renamed", null, null, null, null)
        ));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void disbandTeam_deletesRequestsMembersAndTeamForLead() {
        loginAs(lead);
        HackathonTeam team = HackathonTeam.builder()
                .id(50).name("ByteForce").event(upcomingEvent).lead(lead).maxSize(4).status(TeamStatus.OPEN).build();
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(team));

        hackathonTeamService.disbandTeam(50);

        verify(teamRequestRepository).deleteAllByTeamId(50);
        verify(teamMemberRepository).deleteAllByTeamId(50);
        verify(hackathonTeamRepository).delete(team);
    }

    @Test
    void leaveTeam_reopensFullTeamWhenMemberLeaves() {
        loginAs(member);
        HackathonTeam team = HackathonTeam.builder()
                .id(50).name("ByteForce").event(upcomingEvent).lead(lead).maxSize(2).status(TeamStatus.FULL).build();
        TeamMember membership = TeamMember.builder().id(9).team(team).event(upcomingEvent).user(member).build();
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(team));
        when(teamMemberRepository.findByTeamIdAndUserId(50, 2)).thenReturn(Optional.of(membership));

        hackathonTeamService.leaveTeam(50);

        verify(teamMemberRepository).delete(membership);
        assertEquals(TeamStatus.OPEN, team.getStatus());
        verify(hackathonTeamRepository).save(team);
    }

    @Test
    void leaveTeam_rejectsLead() {
        loginAs(lead);
        HackathonTeam team = HackathonTeam.builder()
                .id(50).name("ByteForce").event(upcomingEvent).lead(lead).maxSize(2).status(TeamStatus.OPEN).build();
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(team));

        AcmException ex = assertThrows(AcmException.class, () -> hackathonTeamService.leaveTeam(50));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void leaveTeam_rejectsAfterHackathonStarted() {
        loginAs(member);
        Event started = Event.builder()
                .id(11).title("Started").startDate(LocalDateTime.now().minusHours(1)).ended(false).build();
        HackathonTeam team = HackathonTeam.builder()
                .id(50).name("ByteForce").event(started).lead(lead).maxSize(2).status(TeamStatus.OPEN).build();
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(team));

        AcmException ex = assertThrows(AcmException.class, () -> hackathonTeamService.leaveTeam(50));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(teamMemberRepository, never()).delete(any());
    }
}
