package com.pecacm.backend.services;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.Template;
import com.pecacm.backend.entities.Transaction;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.enums.Branch;
import com.pecacm.backend.enums.EventRole;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.factory.TemplateFactory;
import com.pecacm.backend.model.EndEventDetails;
import com.pecacm.backend.model.EndEventSidDetails;
import com.pecacm.backend.repository.EventRepository;
import com.pecacm.backend.repository.TransactionRepository;
import com.pecacm.backend.repository.UserRepository;
import com.pecacm.backend.response.EventAttendeesResponse;
import com.pecacm.backend.response.EventUserDetails;
import jakarta.transaction.Transactional;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.util.Pair;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Validated
public class EventService {

    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final SupportService supportService;
    private final Validator validator;

    public List<Event> findEventsBetweenTwoTimestamps(LocalDate eventsFrom, LocalDate eventsTill, Integer offset, Integer pageSize) {
        return eventRepository
                .findAllByStartDateGreaterThanEqualAndEndDateLessThanEqual(
                        eventsFrom.atStartOfDay(),
                        eventsTill.plusDays(1).atStartOfDay(),
                        PageRequest.of(offset, pageSize)
                );
    }

    public List<Event> findOngoingEvents(Integer offset, Integer pageSize) {
        return eventRepository.findAllByEndedFalse(PageRequest.of(offset, pageSize));
    }

    public Event findById(Integer eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new AcmException("Event doesn't not exist with id :" + eventId, HttpStatus.NOT_FOUND));
    }

    public CertificateEventReference findCertificateEventReference(Integer eventId) {
        boolean teamEvent = eventRepository.isTeamEventById(eventId)
                .orElseThrow(() -> new AcmException(
                        "Event doesn't not exist with id :" + eventId, HttpStatus.NOT_FOUND));
        return new CertificateEventReference(eventRepository.getReferenceById(eventId), teamEvent);
    }

    public record CertificateEventReference(Event event, boolean teamEvent) {
    }

    public Page<Event> findAll(Optional<Integer> offset, Optional<Integer> pageSize) {
        int page = offset.orElse(0);
        int size = pageSize.orElse(Constants.EVENTS_DEFAULT_PAGE_SIZE);
        return eventRepository.findAll(PageRequest.of(page, size));
    }


    public Event attachTemplate(Integer eventId, InputStream templatePdf) {
        return attachTemplate(eventId, templatePdf, null);
    }

    public Event attachTemplate(Integer eventId, InputStream templatePdf, String templateName) {
        Event event = findById(eventId);
        try (InputStream input = templatePdf) {
            Template template = event.getTemplate() == null
                    ? TemplateFactory.createFor(event)
                    : event.getTemplate();
            template.setTemplateName(templateName == null || templateName.isBlank()
                    ? Constants.TEMPLATE_NAME_PREFIX + event.getTitle()
                    : templateName);
            template.setTemplatePdf(input.readAllBytes());
            event.setTemplate(template);

            return eventRepository.save(event);
        } catch (IOException e) {
            throw new AcmException(ErrorConstants.TEMPLATE_UPLOAD_FAILED + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public List<Event> findEventsByBranch(Branch branch, Integer offset, Integer pageSize) {
        return eventRepository.findByBranch(branch,PageRequest.of(offset,pageSize));
    }

    public EventAttendeesResponse findEventUsersByRole(Integer eventId, EventRole eventRole, PageRequest pageRequest) {
        if (eventRole == null) {
            Pair<List<EventUserDetails>, List<EventUserDetails>> organizingTeam = supportService.getNonParticipants(eventId);
            List<EventUserDetails> participants = supportService.getEventParticipants(eventId, pageRequest);
            return new EventAttendeesResponse(organizingTeam.getFirst(), organizingTeam.getSecond(), participants);
        } else {
            List<EventUserDetails> attendees = transactionRepository.findByEventIdAndRole(eventId, eventRole, pageRequest)
                    .stream().map(transaction -> {
                        User user = transaction.getUser();
                        return new EventUserDetails(user.getId(), user.getEmail(), user.getName(), user.getDp());
                    }).toList();

            return switch (eventRole) {
                case ORGANIZER -> new EventAttendeesResponse(attendees, new ArrayList<>(), new ArrayList<>());
                case PUBLICITY -> new EventAttendeesResponse(new ArrayList<>(), attendees, new ArrayList<>());
                case PARTICIPANT -> new EventAttendeesResponse(new ArrayList<>(), new ArrayList<>(), attendees);
            };
        }
    }

    public Event save(Event event) {
        validate(event);
        try {
            return eventRepository.save(event);
        } catch (Exception e) {
            throw new AcmException("Event not created, " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public Event update(Event updatedEvent, int eventId) {
        Optional<Event> event = eventRepository.findById(eventId);
        if (event.isEmpty() || !Objects.equals(event.get().getId(), eventId)) {
            throw new AcmException("Event cannot be updated", HttpStatus.BAD_REQUEST);
        }
        updatedEvent.setId(eventId);
        validate(updatedEvent);
        return eventRepository.save(updatedEvent);
    }

    private void validate(Event event) {
        Set<ConstraintViolation<Event>> violations = validator.validate(event);
        if (violations.isEmpty()) {
            return;
        }

        String message = violations.stream()
                .sorted(Comparator.comparing(violation -> violation.getPropertyPath().toString()))
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining("; "));
        throw new AcmException(message, HttpStatus.BAD_REQUEST);
    }

    public void deletebyId(int eventId) {
        try {
            eventRepository.deleteById(eventId);
        } catch (Exception ex) {
            throw new AcmException("Event cannot be deleted, eventId=" + eventId, HttpStatus.BAD_REQUEST);
        }
    }

    @Transactional
    public void endEvent(int eventId, EndEventDetails endEventDetails) {

        Event event = eventRepository.findById(eventId)
                        .orElseThrow(() -> new AcmException("Event not found", HttpStatus.NOT_FOUND));

        if (event.isEnded()) {
            throw new AcmException("Event has already ended", HttpStatus.BAD_REQUEST);
        }

        updateEventRoles(endEventDetails.getContributors(), EventRole.ORGANIZER, event, endEventDetails);
        updateEventRoles(endEventDetails.getPublicity(), EventRole.PUBLICITY, event, endEventDetails);
        updateEventRoles(endEventDetails.getParticipants(), EventRole.PARTICIPANT, event, endEventDetails);

        event.setEnded(true);
        eventRepository.save(event);
    }

    @Transactional
    public void endEventBySid(@NotNull Integer eventId, EndEventSidDetails endEventSidDetails) {
        List<String> participants = userRepository.findBySidIn(endEventSidDetails.getParticipants())
                .stream()
                .map(User::getEmail)
                .toList();
        EndEventDetails endEventDetails = EndEventDetails.builder()
                .contributors(endEventSidDetails.getContributors())
                .publicity(endEventSidDetails.getPublicity())
                .participants(participants)
                .contributorXp(endEventSidDetails.getContributorXp())
                .publicityXp(endEventSidDetails.getPublicityXp())
                .participantXp(endEventSidDetails.getParticipantXp())
                .build();
        endEvent(eventId, endEventDetails);
    }

    private void updateEventRoles(List<String> emails, EventRole eventRole, Event event, EndEventDetails endEventDetails) {
        List<User> users = userRepository.findByEmailIn(emails);

        List<Transaction> transactions = users.stream().map(user -> {
            Integer xp = endEventDetails.getXp(eventRole);
            user.setXp(user.getXp() + xp);

            return Transaction.builder()
                    .event(event)
                    .xp(xp)
                    .user(user)
                    .role(eventRole)
                    .date(LocalDateTime.now())
                    .build();
        }).toList();

        transactionRepository.saveAll(transactions);
        userRepository.saveAll(users);
    }


    public Optional<Event> getNextEvent(LocalDateTime currDateTime) {
        return eventRepository.getNearestEvent(currDateTime);
    }

    public List<Event> searchEventByPattern(String query) {
        return eventRepository.findTop5ByTitleContainingIgnoreCase(query);
    }
}
