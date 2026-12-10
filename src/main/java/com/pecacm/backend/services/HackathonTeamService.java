package com.pecacm.backend.services;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.HackathonTeam;
import com.pecacm.backend.entities.TeamMember;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.enums.EventStatus;
import com.pecacm.backend.enums.TeamRequestStatus;
import com.pecacm.backend.enums.TeamStatus;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.CreateTeamRequest;
import com.pecacm.backend.model.UpdateTeamRequest;
import com.pecacm.backend.repository.EventRepository;
import com.pecacm.backend.repository.HackathonTeamRepository;
import com.pecacm.backend.repository.HackathonTeamSpecifications;
import com.pecacm.backend.repository.TeamMemberRepository;
import com.pecacm.backend.repository.TeamRequestRepository;
import com.pecacm.backend.repository.UserRepository;
import com.pecacm.backend.response.TeamResponse;
import com.pecacm.backend.util.SecurityUtils;
import com.pecacm.backend.util.TeamMatchingUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class HackathonTeamService {

    static final int MAX_TEAM_NAME_LENGTH = 100;
    static final int MAX_TEAM_DESCRIPTION_LENGTH = 1000;
    static final int MIN_TEAM_SIZE = 2;
    static final int MAX_TEAM_SIZE = 10;

    private final HackathonTeamRepository hackathonTeamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final TeamRequestRepository teamRequestRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    public HackathonTeamService(
            HackathonTeamRepository hackathonTeamRepository,
            TeamMemberRepository teamMemberRepository,
            TeamRequestRepository teamRequestRepository,
            EventRepository eventRepository,
            UserRepository userRepository
    ) {
        this.hackathonTeamRepository = hackathonTeamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.teamRequestRepository = teamRequestRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public TeamResponse createTeam(CreateTeamRequest request) {
        if (request == null || request.eventId() == null) {
            throw new AcmException("eventId is required", HttpStatus.BAD_REQUEST);
        }
        User creator = TeamMatchingUtils.requireVerifiedUser(userRepository, SecurityUtils.currentEmail());
        String name = TeamMatchingUtils.requireTextWithMax(request.name(), MAX_TEAM_NAME_LENGTH, "name");
        String description = TeamMatchingUtils.optionalText(
                request.description(), MAX_TEAM_DESCRIPTION_LENGTH, "description"
        );
        Set<String> neededSkills = TeamMatchingUtils.normalizeSkills(request.neededSkills(), true, "neededSkills");
        int maxSize = resolveMaxSize(1, request.membersNeeded(), false);

        Event event = eventRepository.findById(request.eventId())
                .orElseThrow(() -> new AcmException(ErrorConstants.EVENT_NOT_FOUND, HttpStatus.NOT_FOUND));
        TeamMatchingUtils.requireUpcomingHackathon(event);

        if (teamMemberRepository.existsByEventIdAndUserId(event.getId(), creator.getId())) {
            throw new AcmException(ErrorConstants.ALREADY_IN_HACKATHON_TEAM, HttpStatus.CONFLICT);
        }
        if (hackathonTeamRepository.existsByEventIdAndNameIgnoreCase(event.getId(), name)) {
            throw new AcmException(ErrorConstants.TEAM_NAME_EXISTS, HttpStatus.CONFLICT);
        }

        HackathonTeam team;
        try {
            team = hackathonTeamRepository.saveAndFlush(HackathonTeam.builder()
                    .name(name)
                    .event(event)
                    .lead(creator)
                    .description(description)
                    .neededSkills(neededSkills)
                    .maxSize(maxSize)
                    .status(TeamStatus.OPEN)
                    .build());
        } catch (DataIntegrityViolationException ex) {
            throw new AcmException(ErrorConstants.TEAM_NAME_EXISTS, HttpStatus.CONFLICT);
        }

        TeamMember creatorMember;
        try {
            creatorMember = teamMemberRepository.saveAndFlush(TeamMember.builder()
                    .team(team)
                    .event(event)
                    .user(creator)
                    .build());
        } catch (DataIntegrityViolationException ex) {
            throw new AcmException(ErrorConstants.ALREADY_IN_HACKATHON_TEAM, HttpStatus.CONFLICT);
        }

        teamRequestRepository.cancelOtherPendingRequestsForUserInEvent(
                creator.getId(),
                event.getId(),
                -1,
                TeamRequestStatus.PENDING,
                TeamRequestStatus.CANCELLED,
                LocalDateTime.now()
        );

        return TeamResponse.from(team, List.of(creatorMember));
    }

    @Transactional
    public TeamResponse updateTeam(Integer teamId, UpdateTeamRequest request) {
        if (request == null) {
            throw new AcmException("Update payload is required", HttpStatus.BAD_REQUEST);
        }
        User caller = TeamMatchingUtils.requireVerifiedUser(userRepository, SecurityUtils.currentEmail());
        HackathonTeam team = TeamMatchingUtils.lockTeam(hackathonTeamRepository, teamId);
        TeamMatchingUtils.requireLead(team, caller);
        TeamMatchingUtils.requireUpcomingHackathon(team.getEvent());

        List<TeamMember> members = teamMemberRepository.findAllWithUserByTeamIdIn(List.of(teamId));
        int currentSize = members.size();

        if (request.name() != null) {
            String name = TeamMatchingUtils.requireTextWithMax(request.name(), MAX_TEAM_NAME_LENGTH, "name");
            if (hackathonTeamRepository.existsByEventIdAndNameIgnoreCaseAndIdNot(team.getEvent().getId(), name, teamId)) {
                throw new AcmException(ErrorConstants.TEAM_NAME_EXISTS, HttpStatus.CONFLICT);
            }
            team.setName(name);
        }
        if (request.description() != null) {
            team.setDescription(TeamMatchingUtils.optionalText(
                    request.description(), MAX_TEAM_DESCRIPTION_LENGTH, "description"
            ));
        }
        if (request.neededSkills() != null) {
            Set<String> neededSkills = TeamMatchingUtils.normalizeSkills(request.neededSkills(), true, "neededSkills");
            team.getNeededSkills().clear();
            team.getNeededSkills().addAll(neededSkills);
        }
        if (request.membersNeeded() != null) {
            int newMaxSize = resolveMaxSize(currentSize, request.membersNeeded(), true);
            team.setMaxSize(newMaxSize);
            if (newMaxSize == currentSize) {
                team.setStatus(TeamStatus.FULL);
                TeamMatchingUtils.cancelAllPendingRequestsForTeam(teamRequestRepository, teamId);
            } else if (team.getStatus() == TeamStatus.FULL) {
                team.setStatus(TeamStatus.OPEN);
            }
        }
        if (request.status() != null) {
            applyRequestedStatus(team, request.status(), currentSize, teamId);
        }

        HackathonTeam saved = hackathonTeamRepository.saveAndFlush(team);
        return TeamResponse.from(saved, members);
    }

    @Transactional
    public void disbandTeam(Integer teamId) {
        User caller = TeamMatchingUtils.requireVerifiedUser(userRepository, SecurityUtils.currentEmail());
        HackathonTeam team = TeamMatchingUtils.lockTeam(hackathonTeamRepository, teamId);
        TeamMatchingUtils.requireLead(team, caller);

        teamRequestRepository.deleteAllByTeamId(teamId);
        teamMemberRepository.deleteAllByTeamId(teamId);
        hackathonTeamRepository.delete(team);
    }

    @Transactional
    public void leaveTeam(Integer teamId) {
        User caller = TeamMatchingUtils.requireVerifiedUser(userRepository, SecurityUtils.currentEmail());
        HackathonTeam team = TeamMatchingUtils.lockTeam(hackathonTeamRepository, teamId);
        if (Objects.equals(team.getLead().getId(), caller.getId())) {
            throw new AcmException(ErrorConstants.LEAD_CANNOT_LEAVE, HttpStatus.BAD_REQUEST);
        }

        TeamMember member = teamMemberRepository.findByTeamIdAndUserId(teamId, caller.getId())
                .orElseThrow(() -> new AcmException(ErrorConstants.NOT_TEAM_MEMBER, HttpStatus.NOT_FOUND));
        teamMemberRepository.delete(member);

        if (team.getStatus() == TeamStatus.FULL && team.getEvent().getEffectiveStatus() == EventStatus.UPCOMING) {
            team.setStatus(TeamStatus.OPEN);
            hackathonTeamRepository.save(team);
        }
    }

    @Transactional(readOnly = true)
    public List<TeamResponse> browseOpenTeams(
            Integer eventId,
            List<String> rawSkills,
            Integer minOpenSpots,
            Integer maxSize,
            Integer offset,
            Integer pageSize
    ) {
        if (minOpenSpots != null && minOpenSpots < 1) {
            throw new AcmException("minOpenSpots must be >= 1", HttpStatus.BAD_REQUEST);
        }
        if (maxSize != null && (maxSize < MIN_TEAM_SIZE || maxSize > MAX_TEAM_SIZE)) {
            throw new AcmException(
                    "maxSize must be between " + MIN_TEAM_SIZE + " and " + MAX_TEAM_SIZE,
                    HttpStatus.BAD_REQUEST
            );
        }

        Set<String> skills = TeamMatchingUtils.normalizeSkillFilter(rawSkills);
        PageRequest pageRequest = TeamMatchingUtils.pageRequest(
                offset,
                pageSize,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        );

        List<HackathonTeam> teams = hackathonTeamRepository.findAll(
                HackathonTeamSpecifications.openTeamsWithFilters(
                        eventId,
                        skills,
                        minOpenSpots,
                        maxSize,
                        LocalDateTime.now()
                ),
                pageRequest
        ).getContent();

        return buildTeamResponses(teams);
    }

    @Transactional(readOnly = true)
    public TeamResponse getTeamById(Integer teamId) {
        HackathonTeam team = hackathonTeamRepository.findWithDetailsById(teamId)
                .orElseThrow(() -> new AcmException(ErrorConstants.TEAM_NOT_FOUND, HttpStatus.NOT_FOUND));
        List<TeamMember> members = teamMemberRepository.findAllWithUserByTeamIdIn(List.of(teamId));
        return TeamResponse.from(team, members);
    }

    @Transactional(readOnly = true)
    public List<TeamResponse> getMyTeams() {
        User caller = TeamMatchingUtils.requireVerifiedUser(userRepository, SecurityUtils.currentEmail());
        return buildTeamResponses(hackathonTeamRepository.findAllByMemberUserId(caller.getId()));
    }

    private List<TeamResponse> buildTeamResponses(List<HackathonTeam> teams) {
        if (teams.isEmpty()) {
            return List.of();
        }
        List<Integer> teamIds = teams.stream().map(HackathonTeam::getId).toList();
        Map<Integer, List<TeamMember>> membersByTeamId = teamMemberRepository.findAllWithUserByTeamIdIn(teamIds)
                .stream()
                .collect(Collectors.groupingBy(member -> member.getTeam().getId()));

        return teams.stream()
                .map(team -> TeamResponse.from(team, membersByTeamId.getOrDefault(team.getId(), List.of())))
                .toList();
    }

    private void applyRequestedStatus(HackathonTeam team, TeamStatus requestedStatus, int currentSize, Integer teamId) {
        if (requestedStatus == TeamStatus.OPEN) {
            if (currentSize >= team.getMaxSize()) {
                throw new AcmException(ErrorConstants.TEAM_FULL, HttpStatus.BAD_REQUEST);
            }
            team.setStatus(TeamStatus.OPEN);
        } else if (requestedStatus == TeamStatus.CLOSED) {
            team.setStatus(TeamStatus.CLOSED);
            TeamMatchingUtils.cancelAllPendingRequestsForTeam(teamRequestRepository, teamId);
        } else if (requestedStatus == TeamStatus.FULL) {
            if (currentSize < team.getMaxSize()) {
                throw new AcmException(
                        "Cannot mark a team FULL while open spots remain; use CLOSED or reduce membersNeeded",
                        HttpStatus.BAD_REQUEST
                );
            }
            team.setStatus(TeamStatus.FULL);
        }
    }

    private static int resolveMaxSize(int currentSize, Integer membersNeeded, boolean allowZero) {
        if (membersNeeded == null) {
            throw new AcmException("membersNeeded is required", HttpStatus.BAD_REQUEST);
        }
        int minNeeded = allowZero ? 0 : 1;
        if (membersNeeded < minNeeded) {
            throw new AcmException("membersNeeded must be >= " + minNeeded, HttpStatus.BAD_REQUEST);
        }
        int maxSize = currentSize + membersNeeded;
        if (maxSize < MIN_TEAM_SIZE || maxSize > MAX_TEAM_SIZE) {
            throw new AcmException(
                    "Total team size must be between " + MIN_TEAM_SIZE + " and " + MAX_TEAM_SIZE,
                    HttpStatus.BAD_REQUEST
            );
        }
        return maxSize;
    }
}
