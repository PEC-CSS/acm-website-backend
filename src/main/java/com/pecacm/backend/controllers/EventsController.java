package com.pecacm.backend.controllers;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.enums.Branch;
import com.pecacm.backend.enums.EventRole;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.EndEventDetails;
import com.pecacm.backend.model.EndEventSidDetails;
import com.pecacm.backend.model.EventRequest;
import com.pecacm.backend.response.EventAttendeesResponse;
import com.pecacm.backend.response.EventResponse;
import com.pecacm.backend.services.EventService;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/events")
public class EventsController {

    private final EventService eventService;

    @Autowired
    public EventsController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    @PreAuthorize(Constants.HAS_ANY_ROLE)
    public ResponseEntity<List<EventResponse>> getAllEvents(@RequestParam @Nullable LocalDate eventsFrom, @RequestParam @Nullable LocalDate eventsTill, @RequestParam @Nullable Integer subgroupId, @RequestParam @Nullable Integer offset, @RequestParam @Nullable Integer pageSize) {
        if (offset == null) offset = 0;
        if (pageSize == null) pageSize = 20; // returning first 20 users

        if (offset < 0) throw new AcmException("offset cannot be < 0", HttpStatus.BAD_REQUEST);
        if (pageSize <= 0) throw new AcmException("pageSize must be >= 0", HttpStatus.BAD_REQUEST);

        if (eventsFrom==null){
            eventsFrom = LocalDate.now().minusYears(99);
        }
        if (eventsTill==null){
            eventsTill = LocalDate.now().plusYears(99);
        }

        if (eventsFrom.isAfter(eventsTill)) {
            throw new AcmException("eventsFrom Date must be <= eventsTill Date", HttpStatus.BAD_REQUEST);
        }

        List<EventResponse> events = eventService.getEventsBetweenTwoTimestamps(eventsFrom, eventsTill, subgroupId, offset, pageSize);

        return ResponseEntity.ok(events);
    }

    @GetMapping("/ongoing")
    @PreAuthorize(Constants.HAS_ANY_ROLE)
    public ResponseEntity<List<EventResponse>> getOngoingEvents(@RequestParam @Nullable Integer offset, @RequestParam @Nullable Integer pageSize) {
        if (offset == null) offset = 0;
        if (pageSize == null) pageSize = 20; // returning first 20 users

        if (offset < 0) throw new AcmException("offset cannot be < 0", HttpStatus.BAD_REQUEST);
        if (pageSize <= 0) throw new AcmException("pageSize must be >= 0", HttpStatus.BAD_REQUEST);
        return ResponseEntity.ok(eventService.getOngoingEvents(offset, pageSize));
    }

    @GetMapping("/{eventId}")
    @PreAuthorize(Constants.HAS_ANY_ROLE)
    public ResponseEntity<EventResponse> getSingleEvent(@PathVariable Integer eventId){
        return ResponseEntity.ok(eventService.getEventResponse(eventId));
    }

    @GetMapping("/branches/{branch}")
    @PreAuthorize(Constants.HAS_ANY_ROLE)
    public ResponseEntity<List<EventResponse>> getEventsByBranch(@PathVariable Branch branch, @RequestParam @Nullable Integer offset, @RequestParam @Nullable Integer pageSize){
        if (offset == null) offset = 0;
        if (pageSize == null) pageSize = 20; // returning first 20 users

        if (offset < 0) throw new AcmException("offset cannot be < 0", HttpStatus.BAD_REQUEST);
        if (pageSize <= 0) throw new AcmException("pageSize must be >= 0", HttpStatus.BAD_REQUEST);

        List<EventResponse> events = eventService.getEventsByBranch(branch,offset, pageSize);
        return ResponseEntity.ok(events);
    }

    @GetMapping("/{eventId}/user")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<EventAttendeesResponse> getEventUsersByRole(@PathVariable Integer eventId, @RequestParam("role") @Nullable EventRole eventRole, @RequestParam @Nullable Integer offset, @RequestParam @Nullable Integer pageSize) {

        if (offset == null) offset = 0;
        if (pageSize == null) pageSize = 20;

        if (offset < 0) throw new AcmException("offset cannot be < 0", HttpStatus.BAD_REQUEST);
        if (pageSize <= 0) throw new AcmException("pageSize must be >= 0", HttpStatus.BAD_REQUEST);

        return ResponseEntity.ok(eventService.getEventUsersByRole(eventId, eventRole, PageRequest.of(offset, pageSize)));
    }

    @PostMapping
    @PreAuthorize(Constants.HAS_ROLE_EB_AND_ABOVE)
    public ResponseEntity<EventResponse> createEvent(@RequestBody EventRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.createEvent(request));
    }

    @PutMapping("/{eventId}")
    @PreAuthorize(Constants.HAS_ROLE_EB_AND_ABOVE)
    public ResponseEntity<EventResponse> updateEvent(@RequestBody EventRequest request, @PathVariable Integer eventId){
        return ResponseEntity.ok(eventService.updateEvent(request, eventId));
    }

    @DeleteMapping("/{eventId}")
    @PreAuthorize(Constants.HAS_ROLE_CORE_AND_ABOVE)
    public ResponseEntity<Void> deleteEvent(@PathVariable Integer eventId) {
        eventService.deleteEvent(eventId);
        return ResponseEntity.status(HttpStatus.OK).build();

    }

    @PostMapping("/{eventId}/end")
    @PreAuthorize(Constants.HAS_ROLE_CORE_AND_ABOVE)
    public ResponseEntity<Void> endEvent(@PathVariable Integer eventId, @RequestBody EndEventDetails endEventDetails) {
        eventService.endEvent(eventId, endEventDetails);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{eventId}/end/sid")
    @PreAuthorize(Constants.HAS_ROLE_CORE_AND_ABOVE)
    public ResponseEntity<Void> endEventBySid(@PathVariable Integer eventId, @RequestBody EndEventSidDetails endEventSidDetails) {
        eventService.endEventBySid(eventId, endEventSidDetails);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/next")
    @PreAuthorize(Constants.HAS_ANY_ROLE)
    public ResponseEntity<EventResponse> nextEvent(@RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @Nonnull LocalDate date) {
        LocalDateTime currDateTime = LocalDateTime.of(date, LocalTime.of(0, 0));
        EventResponse nextEvent = eventService.getNextEvent(currDateTime);
        return ResponseEntity.ok(nextEvent);
    }

    @GetMapping("/search/pattern")
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public List<EventResponse> searchEventByPattern(@RequestParam String query){
        return eventService.searchEventByPattern(query);
    }
}
