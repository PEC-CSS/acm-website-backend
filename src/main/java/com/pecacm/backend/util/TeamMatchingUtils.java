package com.pecacm.backend.util;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.HackathonTeam;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.enums.EventStatus;
import com.pecacm.backend.enums.TeamRequestStatus;
import com.pecacm.backend.enums.TeamStatus;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.repository.HackathonTeamRepository;
import com.pecacm.backend.repository.TeamRequestRepository;
import com.pecacm.backend.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class TeamMatchingUtils {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 50;
    public static final int MAX_SKILL_LENGTH = 64;
    public static final int MAX_SKILLS_COUNT = 15;

    private TeamMatchingUtils() {
    }

    public static User requireVerifiedUser(UserRepository userRepository, String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AcmException(ErrorConstants.USER_NOT_FOUND, HttpStatus.NOT_FOUND));
        if (!Boolean.TRUE.equals(user.getVerified())) {
            throw new AcmException(ErrorConstants.USER_NOT_VERIFIED, HttpStatus.FORBIDDEN);
        }
        return user;
    }

    public static String requireTextWithMax(String value, int maxLength, String fieldName) {
        String trimmed = RequestUtils.requireText(value, fieldName);
        if (trimmed.length() > maxLength) {
            throw new AcmException(fieldName + " cannot exceed " + maxLength + " characters", HttpStatus.BAD_REQUEST);
        }
        return trimmed;
    }

    public static String optionalText(String value, int maxLength, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new AcmException(fieldName + " cannot exceed " + maxLength + " characters", HttpStatus.BAD_REQUEST);
        }
        return trimmed;
    }

    public static Set<String> normalizeSkills(Collection<String> rawSkills, boolean required, String fieldName) {
        Set<String> normalized = new LinkedHashSet<>();
        if (rawSkills != null) {
            for (String raw : rawSkills) {
                if (raw == null || raw.isBlank()) {
                    throw new AcmException(fieldName + " cannot contain blank values", HttpStatus.BAD_REQUEST);
                }
                String clean = raw.trim().toLowerCase(Locale.ROOT);
                if (clean.length() > MAX_SKILL_LENGTH) {
                    throw new AcmException(
                            fieldName + " items cannot exceed " + MAX_SKILL_LENGTH + " characters",
                            HttpStatus.BAD_REQUEST
                    );
                }
                normalized.add(clean);
            }
        }
        if (required && normalized.isEmpty()) {
            throw new AcmException(fieldName + " must contain at least one skill", HttpStatus.BAD_REQUEST);
        }
        if (normalized.size() > MAX_SKILLS_COUNT) {
            throw new AcmException(
                    fieldName + " cannot contain more than " + MAX_SKILLS_COUNT + " skills",
                    HttpStatus.BAD_REQUEST
            );
        }
        return normalized;
    }

    /* Supports both ?skills=ml,backend and ?skills=ml&skills=backend query formats */
    public static Set<String> normalizeSkillFilter(Collection<String> rawSkills) {
        Set<String> normalized = new LinkedHashSet<>();
        if (rawSkills == null || rawSkills.isEmpty()) {
            return normalized;
        }
        for (String entry : rawSkills) {
            if (entry == null || entry.isBlank()) {
                continue;
            }
            Arrays.stream(entry.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(s -> s.toLowerCase(Locale.ROOT))
                    .forEach(normalized::add);
        }
        if (normalized.size() > MAX_SKILLS_COUNT) {
            throw new AcmException(
                    "skills filter cannot contain more than " + MAX_SKILLS_COUNT + " skills",
                    HttpStatus.BAD_REQUEST
            );
        }
        return normalized;
    }

    public static PageRequest pageRequest(Integer offset, Integer pageSize, Sort sort) {
        int resolvedOffset = offset == null ? 0 : offset;
        int resolvedPageSize = pageSize == null ? DEFAULT_PAGE_SIZE : pageSize;
        if (resolvedOffset < 0) {
            throw new AcmException("offset cannot be < 0", HttpStatus.BAD_REQUEST);
        }
        if (resolvedPageSize <= 0 || resolvedPageSize > MAX_PAGE_SIZE) {
            throw new AcmException(
                    "pageSize must be between 1 and " + MAX_PAGE_SIZE,
                    HttpStatus.BAD_REQUEST
            );
        }
        return PageRequest.of(resolvedOffset, resolvedPageSize, sort);
    }

    public static HackathonTeam lockTeam(HackathonTeamRepository teamRepository, Integer teamId) {
        return teamRepository.findByIdForUpdate(teamId)
                .orElseThrow(() -> new AcmException(ErrorConstants.TEAM_NOT_FOUND, HttpStatus.NOT_FOUND));
    }

    public static void requireUpcomingHackathon(Event event) {
        if (event.getEffectiveStatus() != EventStatus.UPCOMING) {
            throw new AcmException(ErrorConstants.HACKATHON_ALREADY_STARTED, HttpStatus.BAD_REQUEST);
        }
    }

    public static void requireLead(HackathonTeam team, User user) {
        if (!Objects.equals(team.getLead().getId(), user.getId())) {
            throw new AcmException(ErrorConstants.NOT_TEAM_LEAD, HttpStatus.FORBIDDEN);
        }
    }

    public static void requireTeamAcceptingMembers(HackathonTeam team, long currentCount) {
        requireUpcomingHackathon(team.getEvent());
        if (team.getStatus() == TeamStatus.FULL || currentCount >= team.getMaxSize()) {
            throw new AcmException(ErrorConstants.TEAM_FULL, HttpStatus.BAD_REQUEST);
        }
        if (team.getStatus() != TeamStatus.OPEN) {
            throw new AcmException(ErrorConstants.TEAM_NOT_OPEN, HttpStatus.BAD_REQUEST);
        }
    }

    public static void cancelAllPendingRequestsForTeam(TeamRequestRepository requestRepository, Integer teamId) {
        requestRepository.updatePendingStatusByTeamId(
                teamId,
                TeamRequestStatus.PENDING,
                TeamRequestStatus.CANCELLED,
                LocalDateTime.now()
        );
    }
}
