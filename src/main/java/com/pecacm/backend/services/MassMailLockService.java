package com.pecacm.backend.services;

import com.pecacm.backend.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class MassMailLockService {

    private static final Duration STALE_AFTER = Duration.ofMinutes(30);

    private final EventRepository eventRepository;

    @Transactional
    public boolean tryAcquire(Integer eventId) {
        LocalDateTime now = LocalDateTime.now();

        if (eventRepository.acquireMailingLock(eventId, now) == 1) {
            log.info("Acquired mass mail lock for event {}", eventId);
            return true;
        }

        if (eventRepository.acquireStaleMailingLock(eventId, now, now.minus(STALE_AFTER)) == 1) {
            log.warn("Took over stale mass mail lock for event {}", eventId);
            return true;
        }

        log.warn("Mass mail already in progress for event {} - duplicate request ignored", eventId);
        return false;
    }

    /**
     * Heartbeat so a long-running job is not mistaken for a stale lock.
     */
    @Transactional
    public void refresh(Integer eventId) {
        eventRepository.refreshMailingLock(eventId, LocalDateTime.now());
    }

    @Transactional
    public void release(Integer eventId) {
        eventRepository.releaseMailingLock(eventId);
        log.info("Released mass mail lock for event {}", eventId);
    }
}
