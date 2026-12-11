package com.pecacm.backend.controllers;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.enums.Branch;
import com.pecacm.backend.enums.EventRole;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.mapper.EventMapper;
import com.pecacm.backend.model.EndEventDetails;
import com.pecacm.backend.model.EndEventSidDetails;
import com.pecacm.backend.model.EventRequest;
import com.pecacm.backend.response.EventAttendeesResponse;
import com.pecacm.backend.response.EventResponse;
import com.pecacm.backend.services.EventService;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
@Validated
public class EventsController {

    private final EventService eventService;
    private final EventMapper eventMapper;

    @GetMapping
    @PreAuthorize(Constants.HAS_ANY_ROLE)
    public ResponseEntity<List<EventResponse>> getAllEvents(
            @RequestParam @Nullable LocalDate eventsFrom,
            @RequestParam @Nullable LocalDate eventsTill,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = ErrorConstants.OFFSET_NOT_NEGATIVE) Integer offset,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = ErrorConstants.PAGE_SIZE_POSITIVE) Integer pageSize) {
        if (eventsFrom == null) {
            eventsFrom = LocalDate.now().minusYears(99);
        }
        if (eventsTill == null) {
            eventsTill = LocalDate.now().plusYears(99);
        }

        if (eventsFrom.isAfter(eventsTill)) {
            throw new AcmException("eventsFrom Date must be <= eventsTill Date", HttpStatus.BAD_REQUEST);
        }

        List<EventResponse> events = eventService.findEventsBetweenTwoTimestamps(eventsFrom, eventsTill, offset, pageSize)
                .stream()
                .map(eventMapper::toResponse)
                .toList();
        return ResponseEntity.ok(events);
    }

    @GetMapping("/ongoing")
    @PreAuthorize(Constants.HAS_ANY_ROLE)
    public ResponseEntity<List<EventResponse>> getOngoingEvents(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = ErrorConstants.OFFSET_NOT_NEGATIVE) Integer offset,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = ErrorConstants.PAGE_SIZE_POSITIVE) Integer pageSize) {
        List<EventResponse> events = eventService.findOngoingEvents(offset, pageSize).stream()
                .map(eventMapper::toResponse)
                .toList();
        return ResponseEntity.ok(events);
    }

    @GetMapping("/{eventId}")
    @PreAuthorize(Constants.HAS_ANY_ROLE)
    public ResponseEntity<EventResponse> getSingleEvent(@PathVariable Integer eventId){
        Event event = eventService.findById(eventId);
        return ResponseEntity.ok(eventMapper.toResponse(event));
    }

    @GetMapping("/branches/{branch}")
    @PreAuthorize(Constants.HAS_ANY_ROLE)
    public ResponseEntity<List<EventResponse>> getEventsByBranch(
            @PathVariable Branch branch,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = ErrorConstants.OFFSET_NOT_NEGATIVE) Integer offset,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = ErrorConstants.PAGE_SIZE_POSITIVE) Integer pageSize) {
        List<EventResponse> events = eventService.findEventsByBranch(branch, offset, pageSize).stream()
                .map(eventMapper::toResponse)
                .toList();
        return ResponseEntity.ok(events);
    }

    @GetMapping("/{eventId}/user")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<EventAttendeesResponse> getEventUsersByRole(
            @PathVariable Integer eventId,
            @RequestParam("role") @Nullable EventRole eventRole,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = ErrorConstants.OFFSET_NOT_NEGATIVE) Integer offset,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = ErrorConstants.PAGE_SIZE_POSITIVE) Integer pageSize) {
        return ResponseEntity.ok(eventService.findEventUsersByRole(eventId, eventRole, PageRequest.of(offset, pageSize)));
    }

    @PostMapping
    @PreAuthorize(Constants.HAS_ROLE_IB_AND_ABOVE)
    public ResponseEntity<EventResponse> createEvent(@Valid @RequestBody EventRequest eventRequest){
        Event createdEvent = eventService.save(eventMapper.toEntity(eventRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(eventMapper.toResponse(createdEvent));
    }

    @PutMapping("/{eventId}")
    @PreAuthorize(Constants.HAS_ROLE_EB_AND_ABOVE)
    public ResponseEntity<EventResponse> updateEvent(@Valid @RequestBody EventRequest eventRequest, @PathVariable Integer eventId){
        Event updatedEvent = eventService.update(eventMapper.toEntity(eventRequest), eventId);
        return (updatedEvent == null) ? ResponseEntity.badRequest().build() : ResponseEntity.ok(eventMapper.toResponse(updatedEvent));
    }

    @DeleteMapping("/{eventId}")
    @PreAuthorize(Constants.HAS_ROLE_CORE_AND_ABOVE)
    public ResponseEntity<Void> deleteEvent(@PathVariable Integer eventId) {
        eventService.deletebyId(eventId);
        return ResponseEntity.status(HttpStatus.OK).build();

    }

    @PostMapping("/{eventId}/end")
    @PreAuthorize(Constants.HAS_ROLE_CORE_AND_ABOVE)
    public ResponseEntity<Void> endEvent(@PathVariable Integer eventId, @Valid @RequestBody EndEventDetails endEventDetails) {
        eventService.endEvent(eventId, endEventDetails);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{eventId}/end/sid")
    @PreAuthorize(Constants.HAS_ROLE_CORE_AND_ABOVE)
    public ResponseEntity<Void> endEventBySid(@PathVariable @NotNull Integer eventId, @Valid @RequestBody EndEventSidDetails endEventSidDetails) {
        eventService.endEventBySid(eventId, endEventSidDetails);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/next")
    @PreAuthorize(Constants.HAS_ANY_ROLE)
    public ResponseEntity<EventResponse> nextEvent(@RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @Nonnull LocalDate date) {
        LocalDateTime currDateTime = LocalDateTime.of(date, LocalTime.of(0, 0));
        return eventService.getNextEvent(currDateTime)
                .map(eventMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/search/pattern")
    public List<EventResponse> searchEventByPattern(@RequestParam String query){
        return eventService.searchEventByPattern(query).stream()
                .map(eventMapper::toResponse)
                .toList();
    }
}
