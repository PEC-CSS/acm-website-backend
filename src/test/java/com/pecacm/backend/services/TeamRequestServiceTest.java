package com.pecacm.backend.services;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.HackathonTeam;
import com.pecacm.backend.entities.TeamMember;
import com.pecacm.backend.entities.TeamRequest;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.enums.EventStatus;
import com.pecacm.backend.enums.TeamRequestStatus;
import com.pecacm.backend.enums.TeamRequestType;
import com.pecacm.backend.enums.TeamStatus;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.JoinTeamRequest;
import com.pecacm.backend.model.TeamInviteRequest;
import com.pecacm.backend.repository.HackathonTeamRepository;
import com.pecacm.backend.repository.TeamMemberRepository;
import com.pecacm.backend.repository.TeamRequestRepository;
import com.pecacm.backend.repository.UserRepository;
import com.pecacm.backend.response.TeamRequestResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TeamRequestServiceTest {

    @Mock
    private HackathonTeamRepository hackathonTeamRepository;
    @Mock
    private TeamMemberRepository teamMemberRepository;
    @Mock
    private TeamRequestRepository teamRequestRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private TeamRequestService teamRequestService;

    private final User lead = User.builder().id(1).name("Lead").email("lead@pec.edu.in").verified(true).build();
    private final User candidate = User.builder().id(2).name("Bob").email("bob@pec.edu.in").verified(true).build();
    private final Event upcomingEvent = Event.builder()
            .id(10).title("PEC Hacks").startDate(LocalDateTime.now().plusDays(3)).ended(false).status(EventStatus.UPCOMING).build();
    private final HackathonTeam openTeam = HackathonTeam.builder()
            .id(50).name("ByteForce").event(upcomingEvent).lead(lead).maxSize(2).status(TeamStatus.OPEN).build();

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
    void inviteUser_rejectsNonLead() {
        loginAs(candidate);
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(openTeam));

        AcmException ex = assertThrows(AcmException.class,
                () -> teamRequestService.inviteUser(50, new TeamInviteRequest(3, "Join us")));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void requestToJoin_rejectsWhenTeamIsFull() {
        loginAs(candidate);
        HackathonTeam fullTeam = HackathonTeam.builder()
                .id(51).name("Full").event(upcomingEvent).lead(lead).maxSize(2).status(TeamStatus.FULL).build();
        when(hackathonTeamRepository.findByIdForUpdate(51)).thenReturn(Optional.of(fullTeam));
        when(teamMemberRepository.countByTeamId(51)).thenReturn(2L);

        AcmException ex = assertThrows(AcmException.class,
                () -> teamRequestService.requestToJoin(51, new JoinTeamRequest("Please add me")));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void acceptInvite_marksMemberFullAndCancelsPendingRequests() {
        loginAs(candidate);
        TeamRequest invite = TeamRequest.builder()
                .id(77).team(openTeam).user(candidate).type(TeamRequestType.INVITE).status(TeamRequestStatus.PENDING).build();
        when(teamRequestRepository.findTeamIdById(77)).thenReturn(Optional.of(50));
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(openTeam));
        when(teamRequestRepository.findWithDetailsById(77)).thenReturn(Optional.of(invite));
        when(teamMemberRepository.countByTeamId(50)).thenReturn(1L);
        when(teamMemberRepository.existsByEventIdAndUserId(10, 2)).thenReturn(false);
        when(teamMemberRepository.saveAndFlush(any(TeamMember.class))).thenAnswer(inv -> inv.getArgument(0));
        when(teamRequestRepository.saveAndFlush(any(TeamRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        TeamRequestResponse response = teamRequestService.acceptRequest(77);

        assertEquals(TeamRequestStatus.ACCEPTED, response.status());
        assertEquals(TeamStatus.FULL, openTeam.getStatus());
        verify(teamRequestRepository).cancelOtherPendingRequestsForUserInEvent(
                eq(2), eq(10), eq(77), eq(TeamRequestStatus.PENDING), eq(TeamRequestStatus.CANCELLED), any());
        verify(teamRequestRepository).updatePendingStatusByTeamId(
                eq(50), eq(TeamRequestStatus.PENDING), eq(TeamRequestStatus.CANCELLED), any());
    }

    @Test
    void acceptInvite_rejectsLeadTryingToAcceptOwnInvite() {
        loginAs(lead);
        TeamRequest invite = TeamRequest.builder()
                .id(77).team(openTeam).user(candidate).type(TeamRequestType.INVITE).status(TeamRequestStatus.PENDING).build();
        when(teamRequestRepository.findTeamIdById(77)).thenReturn(Optional.of(50));
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(openTeam));
        when(teamRequestRepository.findWithDetailsById(77)).thenReturn(Optional.of(invite));

        AcmException ex = assertThrows(AcmException.class, () -> teamRequestService.acceptRequest(77));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void acceptJoinRequest_allowsLeadAndRejectsCandidate() {
        TeamRequest joinRequest = TeamRequest.builder()
                .id(88).team(openTeam).user(candidate).type(TeamRequestType.JOIN_REQUEST).status(TeamRequestStatus.PENDING).build();
        when(teamRequestRepository.findTeamIdById(88)).thenReturn(Optional.of(50));
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(openTeam));
        when(teamRequestRepository.findWithDetailsById(88)).thenReturn(Optional.of(joinRequest));

        loginAs(candidate);
        AcmException forbidden = assertThrows(AcmException.class, () -> teamRequestService.acceptRequest(88));
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatus());

        loginAs(lead);
        when(teamMemberRepository.countByTeamId(50)).thenReturn(1L);
        when(teamMemberRepository.existsByEventIdAndUserId(10, 2)).thenReturn(false);
        when(teamMemberRepository.saveAndFlush(any(TeamMember.class))).thenAnswer(inv -> inv.getArgument(0));
        when(teamRequestRepository.saveAndFlush(any(TeamRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        TeamRequestResponse accepted = teamRequestService.acceptRequest(88);
        assertEquals(TeamRequestStatus.ACCEPTED, accepted.status());
    }

    @Test
    void declineRequest_transitionsPendingToDeclined() {
        loginAs(lead);
        TeamRequest joinRequest = TeamRequest.builder()
                .id(88).team(openTeam).user(candidate).type(TeamRequestType.JOIN_REQUEST).status(TeamRequestStatus.PENDING).build();
        when(teamRequestRepository.findTeamIdById(88)).thenReturn(Optional.of(50));
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(openTeam));
        when(teamRequestRepository.findWithDetailsById(88)).thenReturn(Optional.of(joinRequest));
        when(teamRequestRepository.saveAndFlush(any(TeamRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        TeamRequestResponse response = teamRequestService.declineRequest(88);

        assertEquals(TeamRequestStatus.DECLINED, response.status());
        assertNotNull(response.respondedAt());
    }

    @Test
    void inviteUser_rejectsWhenPendingRequestAlreadyExists() {
        loginAs(lead);
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(openTeam));
        when(teamMemberRepository.countByTeamId(50)).thenReturn(1L);
        when(userRepository.findById(2)).thenReturn(Optional.of(candidate));
        when(teamMemberRepository.existsByEventIdAndUserId(10, 2)).thenReturn(false);
        when(teamRequestRepository.existsByTeamIdAndUserIdAndStatus(50, 2, TeamRequestStatus.PENDING))
                .thenReturn(true);

        AcmException ex = assertThrows(AcmException.class,
                () -> teamRequestService.inviteUser(50, new TeamInviteRequest(2, "Join")));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void acceptRequest_translatesConstraintViolationToConflict() {
        loginAs(candidate);
        TeamRequest invite = TeamRequest.builder()
                .id(77).team(openTeam).user(candidate).type(TeamRequestType.INVITE).status(TeamRequestStatus.PENDING).build();
        when(teamRequestRepository.findTeamIdById(77)).thenReturn(Optional.of(50));
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(openTeam));
        when(teamRequestRepository.findWithDetailsById(77)).thenReturn(Optional.of(invite));
        when(teamMemberRepository.countByTeamId(50)).thenReturn(1L);
        when(teamMemberRepository.existsByEventIdAndUserId(10, 2)).thenReturn(false);
        when(teamMemberRepository.saveAndFlush(any(TeamMember.class)))
                .thenThrow(new DataIntegrityViolationException("uk_team_members_event_user"));

        AcmException ex = assertThrows(AcmException.class, () -> teamRequestService.acceptRequest(77));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void cancelRequest_allowsSenderOnly() {
        TeamRequest joinRequest = TeamRequest.builder()
                .id(88).team(openTeam).user(candidate).type(TeamRequestType.JOIN_REQUEST).status(TeamRequestStatus.PENDING).build();
        when(teamRequestRepository.findTeamIdById(88)).thenReturn(Optional.of(50));
        when(hackathonTeamRepository.findByIdForUpdate(50)).thenReturn(Optional.of(openTeam));
        when(teamRequestRepository.findWithDetailsById(88)).thenReturn(Optional.of(joinRequest));

        loginAs(lead);
        AcmException forbidden = assertThrows(AcmException.class, () -> teamRequestService.cancelRequest(88));
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatus());

        loginAs(candidate);
        when(teamRequestRepository.saveAndFlush(any(TeamRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        TeamRequestResponse cancelled = teamRequestService.cancelRequest(88);
        assertEquals(TeamRequestStatus.CANCELLED, cancelled.status());
    }
}
