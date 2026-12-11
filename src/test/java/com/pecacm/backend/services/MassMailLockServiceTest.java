package com.pecacm.backend.services;

import com.pecacm.backend.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MassMailLockServiceTest {

    @Mock
    private EventRepository eventRepository;

    @InjectMocks
    private MassMailLockService lockService;

    @Test
    void acquiresLockWhenEventIsFree() {
        when(eventRepository.acquireMailingLock(eq(1), any())).thenReturn(1);

        assertTrue(lockService.tryAcquire(1));
        verify(eventRepository, never()).acquireStaleMailingLock(any(), any(), any());
    }

    @Test
    void takesOverStaleLock() {
        when(eventRepository.acquireMailingLock(eq(1), any())).thenReturn(0);
        when(eventRepository.acquireStaleMailingLock(eq(1), any(), any())).thenReturn(1);

        assertTrue(lockService.tryAcquire(1));
    }

    @Test
    void refusesWhenAnotherJobHoldsTheLock() {
        when(eventRepository.acquireMailingLock(eq(1), any())).thenReturn(0);
        when(eventRepository.acquireStaleMailingLock(eq(1), any(), any())).thenReturn(0);

        assertFalse(lockService.tryAcquire(1));
    }

    @Test
    void releaseDelegatesToRepository() {
        lockService.release(1);

        verify(eventRepository).releaseMailingLock(1);
    }
}
