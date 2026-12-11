package com.pecacm.backend.services;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.enums.CertificateSendStatus;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MassMailWorkerTest {

    @Mock
    private TemplateGeneratorService generatorService;

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private CertificateService certificateService;

    @Mock
    private MassMailLockService lockService;

    @Mock
    private ExternalCertificateStore externalCertificateStore;

    @InjectMocks
    private MassMailWorker massMailWorker;

    @Test
    void skipsAlreadySentCertificatesAndMarksNewOnesAsSent() {
        configureCredentials();
        Event event = event();
        Certificate alreadySent = IndividualCertificate.builder()
                .id(10L)
                .recipientEmail("sent@example.com")
                .sendStatus(CertificateSendStatus.SENT)
                .event(event)
                .build();
        Certificate notSent = IndividualCertificate.builder()
                .id(11L)
                .recipientEmail("new@example.com")
                .sendStatus(CertificateSendStatus.PENDING)
                .event(event)
                .build();

        when(lockService.tryAcquire(1)).thenReturn(true);
        when(generatorService.generateCertificatePdf(notSent)).thenReturn(new byte[]{1, 2, 3});
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(Session.getInstance(new Properties())));

        massMailWorker.sendCertificates(event, List.of(alreadySent, notSent), List.of());

        verify(mailSender, times(1)).send(any(MimeMessage.class));
        verify(certificateService).markAsSent(11L);
        verify(certificateService, never()).markAsSent(10L);
        verify(lockService).release(1);
    }

    @Test
    void recordsFailureWhenMailCannotBeSent() {
        configureCredentials();
        Event event = event();
        Certificate certificate = IndividualCertificate.builder()
                .id(20L)
                .recipientEmail("fail@example.com")
                .sendStatus(CertificateSendStatus.PENDING)
                .event(event)
                .build();

        when(lockService.tryAcquire(1)).thenReturn(true);
        when(generatorService.generateCertificatePdf(certificate)).thenReturn(new byte[]{1});
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(MimeMessage.class));

        massMailWorker.sendCertificates(event, List.of(certificate), List.of());

        verify(certificateService).markAsFailed(20L, "smtp down");
        verify(certificateService, never()).markAsSent(anyLong());
        verify(lockService).release(1);
    }

    @Test
    void doesNothingWhenEventLockIsAlreadyHeld() {
        Event event = event();
        Certificate certificate = IndividualCertificate.builder()
                .recipientEmail("x@example.com")
                .event(event)
                .build();

        when(lockService.tryAcquire(1)).thenReturn(false);

        massMailWorker.sendCertificates(event, List.of(certificate), List.of());

        verifyNoInteractions(mailSender, generatorService, certificateService);
        verify(lockService, never()).release(any());
    }

    @Test
    void timeLimitScalesWithCertificateCountAndIsCapped() {
        ReflectionTestUtils.setField(massMailWorker, "baseTimeoutSeconds", 60L);
        ReflectionTestUtils.setField(massMailWorker, "perCertificateSeconds", 10L);
        ReflectionTestUtils.setField(massMailWorker, "maxTimeoutSeconds", 600L);

        assertEquals(Duration.ofSeconds(60), massMailWorker.timeLimitFor(0));
        assertEquals(Duration.ofSeconds(160), massMailWorker.timeLimitFor(10));
        assertEquals(Duration.ofSeconds(600), massMailWorker.timeLimitFor(1000));
    }

    @Test
    void stopsSendingOnceTheTimeLimitIsReached() {
        configureCredentials();
        Event event = event();
        Certificate first = IndividualCertificate.builder()
                .recipientEmail("first@example.com")
                .sendStatus(CertificateSendStatus.PENDING)
                .event(event)
                .build();
        Certificate second = IndividualCertificate.builder()
                .recipientEmail("second@example.com")
                .sendStatus(CertificateSendStatus.PENDING)
                .event(event)
                .build();

        ReflectionTestUtils.setField(massMailWorker, "baseTimeoutSeconds", 60L);
        ReflectionTestUtils.setField(massMailWorker, "perCertificateSeconds", 0L);
        ReflectionTestUtils.setField(massMailWorker, "maxTimeoutSeconds", 0L);
        // Every clock read jumps an hour, so the deadline is already in the past
        // by the time the loop starts.
        ReflectionTestUtils.setField(massMailWorker, "clock", advancingClock(Duration.ofHours(1)));

        when(lockService.tryAcquire(1)).thenReturn(true);

        massMailWorker.sendCertificates(event, List.of(first, second), List.of());

        verifyNoInteractions(mailSender, generatorService);
        verify(certificateService, never()).markAsSent(anyLong());
        verify(certificateService, never()).markAsFailed(anyLong(), any());
        verify(lockService, never()).refresh(any());
        verify(lockService).release(1);
    }

    @Test
    void sendsExternalCertificatesWithoutPersistingThem() {
        configureCredentials();
        Event event = event();
        Certificate external = IndividualCertificate.builder()
                .recipientEmail("external@example.com")
                .event(event)
                .build();

        when(lockService.tryAcquire(1)).thenReturn(true);
        when(generatorService.generateCertificatePdf(external)).thenReturn(new byte[]{1});
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(Session.getInstance(new Properties())));

        massMailWorker.sendCertificates(event, List.of(), List.of(external));

        verify(mailSender, times(1)).send(any(MimeMessage.class));
        verify(certificateService, never()).markAsSent(anyLong());
        verify(certificateService, never()).markAsFailed(anyLong(), any());
        verify(externalCertificateStore).delete(1);
        verify(lockService).release(1);
    }

    @Test
    void writesFailedExternalRecipientsBackToCsv() {
        configureCredentials();
        Event event = event();
        Certificate external = IndividualCertificate.builder()
                .recipientEmail("external@example.com")
                .event(event)
                .build();

        when(lockService.tryAcquire(1)).thenReturn(true);
        when(generatorService.generateCertificatePdf(external)).thenReturn(new byte[]{1});
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(MimeMessage.class));

        massMailWorker.sendCertificates(event, List.of(), List.of(external));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Certificate>> remaining = ArgumentCaptor.forClass(List.class);
        verify(externalCertificateStore).save(eq(1), remaining.capture());
        assertEquals(List.of(external), remaining.getValue());
        verify(externalCertificateStore, never()).delete(any());
        verify(certificateService, never()).markAsFailed(anyLong(), any());
    }

    @Test
    void leavesUnattemptedExternalRecipientsInCsvWhenTimeLimitIsReached() {
        configureCredentials();
        Event event = event();
        Certificate external = IndividualCertificate.builder()
                .recipientEmail("external@example.com")
                .event(event)
                .build();

        ReflectionTestUtils.setField(massMailWorker, "baseTimeoutSeconds", 60L);
        ReflectionTestUtils.setField(massMailWorker, "perCertificateSeconds", 0L);
        ReflectionTestUtils.setField(massMailWorker, "maxTimeoutSeconds", 0L);
        ReflectionTestUtils.setField(massMailWorker, "clock", advancingClock(Duration.ofHours(1)));

        when(lockService.tryAcquire(1)).thenReturn(true);

        massMailWorker.sendCertificates(event, List.of(), List.of(external));

        verifyNoInteractions(mailSender, generatorService);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Certificate>> remaining = ArgumentCaptor.forClass(List.class);
        verify(externalCertificateStore).save(eq(1), remaining.capture());
        assertEquals(List.of(external), remaining.getValue());
        verify(lockService).release(1);
    }

    private Clock advancingClock(Duration step) {
        return new Clock() {
            private Instant current = Instant.parse("2026-01-01T00:00:00Z");

            @Override
            public ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                current = current.plus(step);
                return current;
            }
        };
    }

    private void configureCredentials() {
        ReflectionTestUtils.setField(massMailWorker, "fromEmail", "acm@example.com");
        ReflectionTestUtils.setField(massMailWorker, "mailPassword", "app-password");
    }

    private Event event() {
        return IndividualEvent.builder().id(1).title("Ideathon").build();
    }
}
