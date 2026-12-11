package com.pecacm.backend.services;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.HackathonTeam;
import com.pecacm.backend.entities.TeamMember;
import com.pecacm.backend.entities.TeamRequest;
import com.pecacm.backend.entities.User;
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
import com.pecacm.backend.util.SecurityUtils;
import com.pecacm.backend.util.TeamMatchingUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class TeamRequestService {

    static final int MAX_REQUEST_MESSAGE_LENGTH = 500;

    private final HackathonTeamRepository hackathonTeamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final TeamRequestRepository teamRequestRepository;
    private final UserRepository userRepository;

    public TeamRequestService(
            HackathonTeamRepository hackathonTeamRepository,
            TeamMemberRepository teamMemberRepository,
            TeamRequestRepository teamRequestRepository,
            UserRepository userRepository
    ) {
        this.hackathonTeamRepository = hackathonTeamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.teamRequestRepository = teamRequestRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public TeamRequestResponse inviteUser(Integer teamId, TeamInviteRequest request) {
        if (request == null || request.userId() == null) {
            throw new AcmException("userId is required", HttpStatus.BAD_REQUEST);
        }
        User caller = TeamMatchingUtils.requireVerifiedUser(userRepository, SecurityUtils.currentEmail());
        HackathonTeam team = TeamMatchingUtils.lockTeam(hackathonTeamRepository, teamId);
        TeamMatchingUtils.requireLead(team, caller);
        TeamMatchingUtils.requireTeamAcceptingMembers(team, teamMemberRepository.countByTeamId(teamId));

        User invitee = userRepository.findById(request.userId())
                .orElseThrow(() -> new AcmException(ErrorConstants.USER_NOT_FOUND, HttpStatus.NOT_FOUND));
        if (!Boolean.TRUE.equals(invitee.getVerified())) {
            throw new AcmException(ErrorConstants.USER_NOT_VERIFIED, HttpStatus.BAD_REQUEST);
        }
        if (Objects.equals(invitee.getId(), caller.getId())) {
            throw new AcmException("You cannot invite yourself to your own team", HttpStatus.BAD_REQUEST);
        }
        if (teamMemberRepository.existsByEventIdAndUserId(team.getEvent().getId(), invitee.getId())) {
            throw new AcmException(ErrorConstants.ALREADY_IN_HACKATHON_TEAM, HttpStatus.CONFLICT);
        }
        if (teamRequestRepository.existsByTeamIdAndUserIdAndStatus(
                teamId, invitee.getId(), TeamRequestStatus.PENDING)) {
            throw new AcmException(ErrorConstants.PENDING_REQUEST_EXISTS, HttpStatus.CONFLICT);
        }

        String message = TeamMatchingUtils.optionalText(request.message(), MAX_REQUEST_MESSAGE_LENGTH, "message");
        try {
            TeamRequest invite = teamRequestRepository.saveAndFlush(TeamRequest.builder()
                    .team(team)
                    .user(invitee)
                    .type(TeamRequestType.INVITE)
                    .status(TeamRequestStatus.PENDING)
                    .message(message)
                    .build());

            return TeamRequestResponse.from(invite);
        } catch (DataIntegrityViolationException ex) {
            throw new AcmException(ErrorConstants.PENDING_REQUEST_EXISTS, HttpStatus.CONFLICT);
        }
    }

    @Transactional
    public TeamRequestResponse requestToJoin(Integer teamId, JoinTeamRequest request) {
        User caller = TeamMatchingUtils.requireVerifiedUser(userRepository, SecurityUtils.currentEmail());
        HackathonTeam team = TeamMatchingUtils.lockTeam(hackathonTeamRepository, teamId);
        TeamMatchingUtils.requireTeamAcceptingMembers(team, teamMemberRepository.countByTeamId(teamId));

        if (teamMemberRepository.existsByEventIdAndUserId(team.getEvent().getId(), caller.getId())) {
            throw new AcmException(ErrorConstants.ALREADY_IN_HACKATHON_TEAM, HttpStatus.CONFLICT);
        }
        if (teamRequestRepository.existsByTeamIdAndUserIdAndStatus(
                teamId, caller.getId(), TeamRequestStatus.PENDING)) {
            throw new AcmException(ErrorConstants.PENDING_REQUEST_EXISTS, HttpStatus.CONFLICT);
        }

        String message = request == null
                ? null
                : TeamMatchingUtils.optionalText(request.message(), MAX_REQUEST_MESSAGE_LENGTH, "message");
        try {
            TeamRequest joinRequest = teamRequestRepository.saveAndFlush(TeamRequest.builder()
                    .team(team)
                    .user(caller)
                    .type(TeamRequestType.JOIN_REQUEST)
                    .status(TeamRequestStatus.PENDING)
                    .message(message)
                    .build());

            return TeamRequestResponse.from(joinRequest);
        } catch (DataIntegrityViolationException ex) {
            throw new AcmException(ErrorConstants.PENDING_REQUEST_EXISTS, HttpStatus.CONFLICT);
        }
    }

    @Transactional
    public TeamRequestResponse acceptRequest(Integer requestId) {
        User caller = TeamMatchingUtils.requireVerifiedUser(userRepository, SecurityUtils.currentEmail());
        /* Lock the team before loading TeamRequest so concurrent accepts cannot read stale PENDING state */
        Integer teamId = teamRequestRepository.findTeamIdById(requestId)
                .orElseThrow(() -> new AcmException(ErrorConstants.TEAM_REQUEST_NOT_FOUND, HttpStatus.NOT_FOUND));
        HackathonTeam team = TeamMatchingUtils.lockTeam(hackathonTeamRepository, teamId);
        TeamRequest teamRequest = findRequestWithDetails(requestId);

        authorizeRequestActor(teamRequest, team, caller, false);
        requirePending(teamRequest);

        long currentCount = teamMemberRepository.countByTeamId(team.getId());
        TeamMatchingUtils.requireTeamAcceptingMembers(team, currentCount);

        User joiningUser = teamRequest.getUser();
        if (!Boolean.TRUE.equals(joiningUser.getVerified())) {
            throw new AcmException(ErrorConstants.USER_NOT_VERIFIED, HttpStatus.FORBIDDEN);
        }
        Integer eventId = team.getEvent().getId();
        if (teamMemberRepository.existsByEventIdAndUserId(eventId, joiningUser.getId())) {
            throw new AcmException(ErrorConstants.ALREADY_IN_HACKATHON_TEAM, HttpStatus.CONFLICT);
        }

        try {
            teamMemberRepository.saveAndFlush(TeamMember.builder()
                    .team(team)
                    .event(team.getEvent())
                    .user(joiningUser)
                    .build());
        } catch (DataIntegrityViolationException ex) {
            throw new AcmException(ErrorConstants.ALREADY_IN_HACKATHON_TEAM, HttpStatus.CONFLICT);
        }

        LocalDateTime now = LocalDateTime.now();
        teamRequest.setStatus(TeamRequestStatus.ACCEPTED);
        teamRequest.setRespondedAt(now);
        TeamRequest savedRequest = teamRequestRepository.saveAndFlush(teamRequest);

        teamRequestRepository.cancelOtherPendingRequestsForUserInEvent(
                joiningUser.getId(),
                eventId,
                savedRequest.getId(),
                TeamRequestStatus.PENDING,
                TeamRequestStatus.CANCELLED,
                now
        );

        if (currentCount + 1 >= team.getMaxSize()) {
            team.setStatus(TeamStatus.FULL);
            hackathonTeamRepository.save(team);
            TeamMatchingUtils.cancelAllPendingRequestsForTeam(teamRequestRepository, team.getId());
        }

        return TeamRequestResponse.from(savedRequest);
    }

    @Transactional
    public TeamRequestResponse declineRequest(Integer requestId) {
        return transitionPendingRequest(requestId, TeamRequestStatus.DECLINED, false);
    }

    @Transactional
    public TeamRequestResponse cancelRequest(Integer requestId) {
        return transitionPendingRequest(requestId, TeamRequestStatus.CANCELLED, true);
    }

    @Transactional(readOnly = true)
    public List<TeamRequestResponse> getTeamRequests(Integer teamId, TeamRequestStatus status) {
        User caller = TeamMatchingUtils.requireVerifiedUser(userRepository, SecurityUtils.currentEmail());
        HackathonTeam team = hackathonTeamRepository.findWithDetailsById(teamId)
                .orElseThrow(() -> new AcmException(ErrorConstants.TEAM_NOT_FOUND, HttpStatus.NOT_FOUND));
        TeamMatchingUtils.requireLead(team, caller);

        List<TeamRequest> requests = status == null
                ? teamRequestRepository.findAllWithDetailsByTeamId(teamId)
                : teamRequestRepository.findAllWithDetailsByTeamIdAndStatus(teamId, status);

        return requests.stream().map(TeamRequestResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TeamRequestResponse> getMyRequests(TeamRequestStatus status) {
        User caller = TeamMatchingUtils.requireVerifiedUser(userRepository, SecurityUtils.currentEmail());
        List<TeamRequest> requests = status == null
                ? teamRequestRepository.findAllWithDetailsByUserId(caller.getId())
                : teamRequestRepository.findAllWithDetailsByUserIdAndStatus(caller.getId(), status);

        return requests.stream().map(TeamRequestResponse::from).toList();
    }

    private TeamRequestResponse transitionPendingRequest(
            Integer requestId,
            TeamRequestStatus targetStatus,
            boolean isSenderAction
    ) {
        User caller = TeamMatchingUtils.requireVerifiedUser(userRepository, SecurityUtils.currentEmail());
        Integer teamId = teamRequestRepository.findTeamIdById(requestId)
                .orElseThrow(() -> new AcmException(ErrorConstants.TEAM_REQUEST_NOT_FOUND, HttpStatus.NOT_FOUND));
        HackathonTeam team = TeamMatchingUtils.lockTeam(hackathonTeamRepository, teamId);
        TeamRequest teamRequest = findRequestWithDetails(requestId);

        authorizeRequestActor(teamRequest, team, caller, isSenderAction);
        requirePending(teamRequest);

        teamRequest.setStatus(targetStatus);
        teamRequest.setRespondedAt(LocalDateTime.now());
        return TeamRequestResponse.from(teamRequestRepository.saveAndFlush(teamRequest));
    }

    private TeamRequest findRequestWithDetails(Integer requestId) {
        return teamRequestRepository.findWithDetailsById(requestId)
                .orElseThrow(() -> new AcmException(ErrorConstants.TEAM_REQUEST_NOT_FOUND, HttpStatus.NOT_FOUND));
    }

    private static void requirePending(TeamRequest request) {
        if (request.getStatus() != TeamRequestStatus.PENDING) {
            throw new AcmException(ErrorConstants.REQUEST_NOT_PENDING, HttpStatus.CONFLICT);
        }
    }

    /*
     * Responders (accept/decline): invitee acts on INVITE, lead acts on JOIN_REQUEST.
     * Senders (cancel): lead acts on INVITE, applicant acts on JOIN_REQUEST.
     */
    private static void authorizeRequestActor(
            TeamRequest request,
            HackathonTeam team,
            User caller,
            boolean isSenderAction
    ) {
        boolean isInvitee = Objects.equals(request.getUser().getId(), caller.getId());
        boolean isLead = Objects.equals(team.getLead().getId(), caller.getId());
        boolean allowed = switch (request.getType()) {
            case INVITE -> isSenderAction ? isLead : isInvitee;
            case JOIN_REQUEST -> isSenderAction ? isInvitee : isLead;
        };
        if (!allowed) {
            throw new AcmException(ErrorConstants.REQUEST_ACTION_FORBIDDEN, HttpStatus.FORBIDDEN);
        }
    }
}
