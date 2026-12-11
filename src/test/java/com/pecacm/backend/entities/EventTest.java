package com.pecacm.backend.entities;

import com.pecacm.backend.constants.ErrorConstants;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EventTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 1, 10, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 1, 1, 12, 0);

    @Test
    void acceptsEndAfterStart() {
        Event event = new IndividualEvent();

        event.setStartDate(START);
        event.setEndDate(END);

        assertEquals(START, event.getStartDate());
        assertEquals(END, event.getEndDate());
    }

    @Test
    void rejectsEndBeforeStartWhenBothSet() {
        Event event = new IndividualEvent();
        event.setStartDate(START);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> event.setEndDate(START.minusHours(1)));

        assertEquals(ErrorConstants.EVENT_END_AFTER_START, exception.getMessage());
    }

    @Test
    void rejectsEndEqualToStartWhenBothSet() {
        Event event = new IndividualEvent();
        event.setEndDate(END);

        assertThrows(IllegalArgumentException.class, () -> event.setStartDate(END));
    }

    @Test
    void allowsOneDateWithoutTheOther() {
        Event event = new IndividualEvent();

        assertDoesNotThrow(() -> event.setStartDate(START));
        assertDoesNotThrow(() -> event.setEndDate(END));
    }

    @Test
    void allowsReplacingDatesWithNull() {
        Event event = new IndividualEvent();
        event.setStartDate(START);
        event.setEndDate(END);

        assertDoesNotThrow(() -> event.setEndDate(null));
        assertDoesNotThrow(() -> event.setStartDate(null));
    }
}
