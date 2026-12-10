package com.pecacm.backend.controllers;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.enums.TeamRequestStatus;
import com.pecacm.backend.model.CreateTeamRequest;
import com.pecacm.backend.model.JoinTeamRequest;
import com.pecacm.backend.model.TeamInviteRequest;
import com.pecacm.backend.model.UpdateTeamRequest;
import com.pecacm.backend.response.TeamRequestResponse;
import com.pecacm.backend.response.TeamResponse;
import com.pecacm.backend.services.HackathonTeamService;
import com.pecacm.backend.services.TeamRequestService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/teams")
public class HackathonTeamController {

    private final HackathonTeamService hackathonTeamService;
    private final TeamRequestService teamRequestService;

    public HackathonTeamController(
            HackathonTeamService hackathonTeamService,
            TeamRequestService teamRequestService
    ) {
        this.hackathonTeamService = hackathonTeamService;
        this.teamRequestService = teamRequestService;
    }

    @PostMapping
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<TeamResponse> createTeam(@RequestBody CreateTeamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hackathonTeamService.createTeam(request));
    }

    @GetMapping
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<List<TeamResponse>> browseOpenTeams(
            @RequestParam(required = false) Integer eventId,
            @RequestParam(required = false) List<String> skills,
            @RequestParam(required = false) Integer minOpenSpots,
            @RequestParam(required = false) Integer maxSize,
            @RequestParam(required = false) Integer offset,
            @RequestParam(required = false) Integer pageSize
    ) {
        return ResponseEntity.ok(
                hackathonTeamService.browseOpenTeams(eventId, skills, minOpenSpots, maxSize, offset, pageSize)
        );
    }

    @GetMapping("/my")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<List<TeamResponse>> getMyTeams() {
        return ResponseEntity.ok(hackathonTeamService.getMyTeams());
    }

    @GetMapping("/{teamId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<TeamResponse> getTeamById(@PathVariable Integer teamId) {
        return ResponseEntity.ok(hackathonTeamService.getTeamById(teamId));
    }

    @PutMapping("/{teamId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<TeamResponse> updateTeam(
            @PathVariable Integer teamId,
            @RequestBody UpdateTeamRequest request
    ) {
        return ResponseEntity.ok(hackathonTeamService.updateTeam(teamId, request));
    }

    @DeleteMapping("/{teamId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<Void> disbandTeam(@PathVariable Integer teamId) {
        hackathonTeamService.disbandTeam(teamId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{teamId}/leave")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<Void> leaveTeam(@PathVariable Integer teamId) {
        hackathonTeamService.leaveTeam(teamId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{teamId}/invites")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<TeamRequestResponse> inviteUser(
            @PathVariable Integer teamId,
            @RequestBody TeamInviteRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teamRequestService.inviteUser(teamId, request));
    }

    @PostMapping("/{teamId}/join-requests")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<TeamRequestResponse> requestToJoin(
            @PathVariable Integer teamId,
            @RequestBody(required = false) JoinTeamRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teamRequestService.requestToJoin(teamId, request));
    }

    @GetMapping("/{teamId}/requests")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<List<TeamRequestResponse>> getTeamRequests(
            @PathVariable Integer teamId,
            @RequestParam(required = false) TeamRequestStatus status
    ) {
        return ResponseEntity.ok(teamRequestService.getTeamRequests(teamId, status));
    }

    @GetMapping("/requests/me")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<List<TeamRequestResponse>> getMyRequests(
            @RequestParam(required = false) TeamRequestStatus status
    ) {
        return ResponseEntity.ok(teamRequestService.getMyRequests(status));
    }

    @PostMapping("/requests/{requestId}/accept")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<TeamRequestResponse> acceptRequest(@PathVariable Integer requestId) {
        return ResponseEntity.ok(teamRequestService.acceptRequest(requestId));
    }

    @PostMapping("/requests/{requestId}/decline")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<TeamRequestResponse> declineRequest(@PathVariable Integer requestId) {
        return ResponseEntity.ok(teamRequestService.declineRequest(requestId));
    }

    @DeleteMapping("/requests/{requestId}")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<TeamRequestResponse> cancelRequest(@PathVariable Integer requestId) {
        return ResponseEntity.ok(teamRequestService.cancelRequest(requestId));
    }
}
