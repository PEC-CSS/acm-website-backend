package com.pecacm.backend.services;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.exception.AcmException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MassMailServiceTest {

    @Mock
    private EventService eventService;

    @Mock
    private CertificateService certificateService;

    @Mock
    private ExternalCertificateStore externalCertificateStore;

    @Mock
    private MassMailWorker massMailWorker;

    @InjectMocks
    private MassMailService massMailService;

    @Test
    void queuesStoredCertificatesOfTheEvent() {
        Event event = event();
        List<Certificate> certificates = List.of(
                IndividualCertificate.builder().recipientEmail("a@example.com").event(event).build(),
                IndividualCertificate.builder().recipientEmail("b@example.com").event(event).build());

        when(eventService.findById(1)).thenReturn(event);
        when(certificateService.findByEventId(1)).thenReturn(certificates);
        when(externalCertificateStore.load(event)).thenReturn(List.of());

        int queued = massMailService.sendCertificatesForEvent(1);

        assertEquals(2, queued);
        verify(massMailWorker).sendCertificates(event, certificates, List.of());
    }

    @Test
    void includesExternalRecipientsStagedInCsv() {
        Event event = event();
        List<Certificate> stored = List.of(
                IndividualCertificate.builder().recipientEmail("registered@example.com").event(event).build());
        List<Certificate> external = List.of(
                IndividualCertificate.builder().recipientEmail("external@example.com").event(event).build());

        when(eventService.findById(1)).thenReturn(event);
        when(certificateService.findByEventId(1)).thenReturn(stored);
        when(externalCertificateStore.load(event)).thenReturn(external);

        int queued = massMailService.sendCertificatesForEvent(1);

        assertEquals(2, queued);
        verify(massMailWorker).sendCertificates(event, stored, external);
    }

    @Test
    void rejectsEventWithoutAnyCertificates() {
        Event event = event();

        when(eventService.findById(1)).thenReturn(event);
        when(certificateService.findByEventId(1)).thenReturn(List.of());
        when(externalCertificateStore.load(event)).thenReturn(List.of());

        assertThrows(AcmException.class, () -> massMailService.sendCertificatesForEvent(1));
        verifyNoInteractions(massMailWorker);
    }

    @Test
    void retriesFailedCertificatesOfTheEvent() {
        Event event = event();

        when(eventService.findById(1)).thenReturn(event);

        massMailService.retryFailedForEvent(1);

        verify(massMailWorker).retryFailed(event);
    }

    private Event event() {
        return IndividualEvent.builder().id(1).title("Ideathon").build();
    }
}
