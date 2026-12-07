package com.pecacm.backend.entities;

import com.pecacm.backend.enums.EventStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventStatusTest {

    private static EventStatus statusOf(EventStatus stored, boolean ended, int startsInDays) {
        return Event.builder()
                .status(stored)
                .ended(ended)
                .startDate(LocalDateTime.now().plusDays(startsInDays))
                .build()
                .getEffectiveStatus();
    }

    @Test
    void endedEventsAreCompleted() {
        assertEquals(EventStatus.COMPLETED, statusOf(null, true, -1));
    }

    @Test
    void upcomingAndOngoingFollowTheStartDate() {
        assertEquals(EventStatus.UPCOMING, statusOf(null, false, 1));
        assertEquals(EventStatus.ONGOING, statusOf(EventStatus.UPCOMING, false, -1));
    }

    @Test
    void manualStatusesAreKept() {
        assertEquals(EventStatus.CANCELLED, statusOf(EventStatus.CANCELLED, false, -1));
        assertEquals(EventStatus.ONGOING, statusOf(EventStatus.ONGOING, false, 1));
    }
}
