package com.pecacm.backend.services;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.Template;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.entities.Transaction;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.enums.Branch;
import com.pecacm.backend.enums.EventRole;
import com.pecacm.backend.enums.EventStatus;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.factory.TemplateFactory;
import com.pecacm.backend.model.EndEventDetails;
import com.pecacm.backend.model.EndEventSidDetails;
import com.pecacm.backend.model.EventRequest;
import com.pecacm.backend.model.TeamEventRequest;
import com.pecacm.backend.repository.CertificateRepository;
import com.pecacm.backend.repository.EventImageRepository;
import com.pecacm.backend.repository.EventRepository;
import com.pecacm.backend.repository.SubgroupRepository;
import com.pecacm.backend.repository.TransactionRepository;
import com.pecacm.backend.repository.UserRepository;
import com.pecacm.backend.response.EventAttendeesResponse;
import com.pecacm.backend.response.EventResponse;
import com.pecacm.backend.response.EventUserDetails;
import com.pecacm.backend.util.RequestUtils;
import com.pecacm.backend.util.SecurityUtils;
import jakarta.transaction.Transactional;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.util.Pair;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import com.itextpdf.forms.PdfAcroForm;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Validated
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final SupportService supportService;
    private final SubgroupRepository subgroupRepository;
    private final EventImageRepository eventImageRepository;
    private final CertificateRepository certificateRepository;
    private final ImageStorage imageStorage;
    private final Validator validator;

    @Transactional
    public List<EventResponse> getEventsBetweenTwoTimestamps(LocalDate eventsFrom, LocalDate eventsTill, Integer subgroupId,
                                                            @Min(value = 0, message = ErrorConstants.OFFSET_NOT_NEGATIVE) Integer offset,
                                                            @Min(value = 1, message = ErrorConstants.PAGE_SIZE_POSITIVE) Integer pageSize) {
        LocalDateTime from = eventsFrom.atStartOfDay();
        LocalDateTime till = eventsTill.plusDays(1).atStartOfDay();
        PageRequest page = PageRequest.of(offset, pageSize);
        return toResponses(subgroupId == null
                ? eventRepository.findAllByStartDateGreaterThanEqualAndEndDateLessThanEqual(from, till, page)
                : eventRepository.findAllByStartDateGreaterThanEqualAndEndDateLessThanEqualAndSubgroups_Id(from, till, subgroupId, page));
    }

    @Transactional
    public List<EventResponse> getOngoingEvents(@Min(value = 0, message = ErrorConstants.OFFSET_NOT_NEGATIVE) Integer offset,
                                                @Min(value = 1, message = ErrorConstants.PAGE_SIZE_POSITIVE) Integer pageSize) {
        return toResponses(eventRepository.findOngoing(PageRequest.of(offset, pageSize)));
    }

    @Transactional
    public EventResponse getEventResponse(Integer eventId) {
        return toResponse(getSingleEvent(eventId));
    }

    public Event findById(Integer eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new AcmException("Event doesn't not exist with id :" + eventId, HttpStatus.NOT_FOUND));
    }

    public Event getSingleEvent(Integer eventId) {
        return findById(eventId);
    }

    @Transactional
    public List<EventResponse> getEventsByBranch(Branch branch,
                                                 @Min(value = 0, message = ErrorConstants.OFFSET_NOT_NEGATIVE) Integer offset,
                                                 @Min(value = 1, message = ErrorConstants.PAGE_SIZE_POSITIVE) Integer pageSize) {
        return toResponses(eventRepository.findByBranch(branch,PageRequest.of(offset,pageSize)));
    }

    public CertificateEventReference findCertificateEventReference(Integer eventId) {
        boolean teamEvent = eventRepository.isTeamEventById(eventId)
                .orElseThrow(() -> new AcmException(
                        ErrorConstants.EVENT_NOT_FOUND_BY_ID + eventId, HttpStatus.NOT_FOUND));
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
            byte[] pdf = readBounded(input, Constants.TEMPLATE_MAX_BYTES);
            validateTemplatePdf(pdf);

            Template template = event.getTemplate() == null
                    ? TemplateFactory.createFor(event)
                    : event.getTemplate();
            template.setTemplateName(templateName == null || templateName.isBlank()
                    ? Constants.TEMPLATE_NAME_PREFIX + event.getTitle()
                    : templateName);
            template.setTemplatePdf(pdf);
            event.setTemplate(template);

            return eventRepository.save(event);
        } catch (IOException e) {
            throw new AcmException(ErrorConstants.TEMPLATE_UPLOAD_FAILED + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Rejects files that are not PDFs and PDFs that cannot be filled in,
     * i.e. templates without the mandatory {@code recipient_name} form field.
     */
    private void validateTemplatePdf(byte[] pdf) {
        if (pdf == null || pdf.length == 0) {
            throw new AcmException(ErrorConstants.TEMPLATE_PDF_MISSING, HttpStatus.BAD_REQUEST);
        }
        if (pdf.length < 5 || pdf[0] != '%' || pdf[1] != 'P' || pdf[2] != 'D' || pdf[3] != 'F') {
            throw new AcmException(ErrorConstants.TEMPLATE_INVALID_PDF, HttpStatus.BAD_REQUEST);
        }

        try (PdfReader reader = new PdfReader(new ByteArrayInputStream(pdf));
             PdfDocument document = new PdfDocument(reader)) {
            PdfAcroForm form = PdfAcroForm.getAcroForm(document, false);
            if (form == null || form.getField(Constants.PDF_FIELD_RECIPIENT_NAME) == null) {
                throw new AcmException(ErrorConstants.TEMPLATE_MISSING_RECIPIENT_NAME, HttpStatus.BAD_REQUEST);
            }
        } catch (AcmException e) {
            throw e;
        } catch (Exception e) {
            throw new AcmException(ErrorConstants.TEMPLATE_INVALID_PDF, HttpStatus.BAD_REQUEST);
        }
    }

    private byte[] readBounded(InputStream input, int maxBytes) throws IOException {
        byte[] data = input.readNBytes(maxBytes + 1);
        if (data.length > maxBytes) {
            throw new AcmException(ErrorConstants.TEMPLATE_TOO_LARGE, HttpStatus.PAYLOAD_TOO_LARGE);
        }
        return data;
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

    public EventAttendeesResponse getEventUsersByRole(Integer eventId, EventRole eventRole, PageRequest pageRequest) {
        return findEventUsersByRole(eventId, eventRole, pageRequest);
    }

    @Transactional
    public EventResponse createEvent(EventRequest request) {
        Event event = request instanceof TeamEventRequest teamRequest
                ? TeamEvent.builder().teamSize(teamRequest.getTeamSize()).build()
                : IndividualEvent.builder().build();
        event.setStatus(EventStatus.UPCOMING);
        applyRequest(event, request);
        return toResponse(save(event));
    }

    @Transactional
    public EventResponse updateEvent(EventRequest request, Integer eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new AcmException("Event cannot be updated", HttpStatus.BAD_REQUEST));
        if ((request instanceof TeamEventRequest) != (event instanceof TeamEvent)) {
            throw new AcmException("Event type cannot be changed", HttpStatus.BAD_REQUEST);
        }
        if (request instanceof TeamEventRequest teamRequest && event instanceof TeamEvent teamEvent) {
            teamEvent.setTeamSize(teamRequest.getTeamSize());
        }
        applyRequest(event, request);
        return toResponse(save(event));
    }

    public Event save(Event event) {
        Set<ConstraintViolation<Event>> violations = validator.validate(event);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .sorted(Comparator.comparing(violation -> violation.getPropertyPath().toString()))
                    .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                    .collect(Collectors.joining("; "));
            throw new AcmException(message, HttpStatus.BAD_REQUEST);
        }
        return eventRepository.save(event);
    }

    /* Not @Transactional: constraint violations must surface inside the try block */
    public void deleteEvent(Integer eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new AcmException(ErrorConstants.EVENT_NOT_FOUND_BY_ID + eventId, HttpStatus.NOT_FOUND);
        }
        if (certificateRepository.existsByEventId(eventId)) {
            throw new AcmException(ErrorConstants.EVENT_HAS_CERTIFICATES, HttpStatus.CONFLICT);
        }
        List<String> imagePublicIds = eventImageRepository.findPublicIdsByEventId(eventId);
        try {
            eventRepository.deleteById(eventId);
        } catch (Exception ex) {
            throw new AcmException(ErrorConstants.EVENT_DELETE_FAILED, HttpStatus.CONFLICT);
        }
        imagePublicIds.forEach(imageStorage::deleteQuietly);
    }

    private void applyRequest(Event event, EventRequest request) {
        event.setTitle(RequestUtils.requireText(request.getTitle(), "title"));
        event.setBranch(request.getBranch());
        try {
            event.setStartDate(request.getStartDate());
            event.setEndDate(request.getEndDate());
        } catch (IllegalArgumentException e) {
            throw new AcmException(e.getMessage(), HttpStatus.BAD_REQUEST);
        }
        event.setDescription(request.getDescription());
        event.setRelatedLink(request.getRelatedLink() == null ? "" : request.getRelatedLink());
        event.setVenue(request.getVenue());

        if (request.getStatus() != null) {
            // COMPLETED goes hand in hand with "ended", which only the end-event endpoints may set
            if (event.isEnded() != (request.getStatus() == EventStatus.COMPLETED)) {
                throw new AcmException(event.isEnded()
                        ? "Status of an ended event cannot be changed"
                        : "Use the end event API to complete an event", HttpStatus.BAD_REQUEST);
            }
            event.setStatus(request.getStatus());
        }
        if (request.getParticipantCount() != null) {
            if (request.getParticipantCount() < 0) {
                throw new AcmException("participantCount cannot be negative", HttpStatus.BAD_REQUEST);
            }
            event.setParticipantCount(request.getParticipantCount());
        }
        if (request.getAttendanceSheetLink() != null) {
            // an empty string clears the link
            event.setAttendanceSheetLink(request.getAttendanceSheetLink().isBlank()
                    ? null
                    : RequestUtils.requireHttpUrl(request.getAttendanceSheetLink(), "attendanceSheetLink"));
        }
        if (request.getOrganizerIds() != null) {
            replace(event.getOrganizers(), findAll(userRepository, request.getOrganizerIds(), "organizerIds"));
        }
        if (request.getPresenterIds() != null) {
            replace(event.getPresenters(), findAll(userRepository, request.getPresenterIds(), "presenterIds"));
        }
        if (request.getSubgroupIds() != null) {
            replace(event.getSubgroups(), findAll(subgroupRepository, request.getSubgroupIds(), "subgroupIds"));
        }
    }

    private static <T> List<T> findAll(JpaRepository<T, Integer> repository, List<Integer> ids, String field) {
        Set<Integer> uniqueIds = new HashSet<>(ids);
        if (uniqueIds.contains(null)) {
            throw new AcmException(field + " cannot contain null", HttpStatus.BAD_REQUEST);
        }
        List<T> found = repository.findAllById(uniqueIds);
        if (found.size() != uniqueIds.size()) {
            throw new AcmException(field + " contains an unknown id", HttpStatus.BAD_REQUEST);
        }
        return found;
    }

    private static <T> void replace(Set<T> current, List<T> updated) {
        current.clear();
        current.addAll(updated);
    }

    private EventResponse toResponse(Event event) {
        return EventResponse.from(event, SecurityUtils.isEbOrAbove());
    }

    private List<EventResponse> toResponses(List<Event> events) {
        return events.stream().map(this::toResponse).toList();
    }

    @Transactional
    public void endEvent(int eventId, EndEventDetails endEventDetails) {

        Event event = eventRepository.findById(eventId)
                        .orElseThrow(() -> new AcmException("Event not found", HttpStatus.NOT_FOUND));

        if (event.isEnded()) {
            throw new AcmException("Event has already ended", HttpStatus.BAD_REQUEST);
        }
        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new AcmException("A cancelled event cannot be ended", HttpStatus.BAD_REQUEST);
        }

        updateEventRoles(endEventDetails.getContributors(), EventRole.ORGANIZER, event, endEventDetails);
        updateEventRoles(endEventDetails.getPublicity(), EventRole.PUBLICITY, event, endEventDetails);
        updateEventRoles(endEventDetails.getParticipants(), EventRole.PARTICIPANT, event, endEventDetails);

        event.setEnded(true);
        event.setStatus(EventStatus.COMPLETED);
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


    @Transactional
    public EventResponse getNextEvent(LocalDateTime currDateTime) {
        return eventRepository.getNearestEvent(currDateTime).map(this::toResponse).orElse(null);
    }

    @Transactional
    public List<EventResponse> searchEventByPattern(String query) {
        return toResponses(eventRepository.findTop5ByTitleContainingIgnoreCase(query));
    }
}
