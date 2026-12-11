package com.pecacm.backend.services;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.entities.Transaction;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.enums.CertificateSendStatus;
import com.pecacm.backend.enums.EventRole;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.CertificateRequest;
import com.pecacm.backend.model.TeamCertificateUpdateRequest;
import com.pecacm.backend.repository.CertificateRepository;
import com.pecacm.backend.repository.TransactionRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CertificateServiceTest {

    @Mock
    private CertificateRepository certificateRepository;

    @Mock
    private EventService eventService;

    @Mock
    private TransactionRepository transactionRepository;

    private CertificateService certificateService;

    @BeforeEach
    void setUp() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        certificateService = new CertificateService(certificateRepository, eventService, transactionRepository,
                validator, Clock.system(ZoneId.of("Asia/Kolkata")));
    }

    @Test
    void createsCertificatesOnlyForParticipantsWithoutOne() {
        Event event = IndividualEvent.builder().id(1).title("Ideathon").build();
        User ada = User.builder().name("Ada").email("ada@example.com").build();
        User alan = User.builder().name("Alan").email("alan@example.com").build();
        Transaction alreadyHasCertificate = Transaction.builder().event(event).user(ada).build();
        Transaction missingCertificate = Transaction.builder().event(event).user(alan).build();

        when(eventService.findById(1)).thenReturn(event);
        when(transactionRepository.findListByEventIdAndRoles(1, List.of(EventRole.PARTICIPANT)))
                .thenReturn(List.of(alreadyHasCertificate, missingCertificate));
        when(certificateRepository.existsByRecipientEmailAndEventId("ada@example.com", 1)).thenReturn(true);
        when(certificateRepository.existsByRecipientEmailAndEventId("alan@example.com", 1)).thenReturn(false);
        when(certificateRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        CertificateService.ParticipantSyncResult result =
                certificateService.createCertificatesForParticipants(1);

        assertEquals(2, result.participants());
        assertEquals(1, result.created().size());
        assertEquals("alan@example.com", result.created().get(0).getRecipientEmail());
        assertEquals(CertificateSendStatus.PENDING, result.created().get(0).getSendStatus());
        verify(certificateRepository).save(any(Certificate.class));
    }

    @Test
    void createsTeamCertificateForTeamEventRequest() {
        Event event = TeamEvent.builder().id(1).title("Hackathon").build();
        CertificateRequest request = CertificateRequest.builder()
                .recipientName("Ada")
                .recipientEmail("ada@example.com")
                .eventId(1)
                .teamName("Byte Benders")
                .build();

        when(eventService.findCertificateEventReference(1))
                .thenReturn(new EventService.CertificateEventReference(event, true));
        when(certificateRepository.existsByRecipientEmailAndEventId("ada@example.com", 1)).thenReturn(false);
        when(certificateRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Certificate created = certificateService.create(request);

        TeamCertificate teamCertificate = assertInstanceOf(TeamCertificate.class, created);
        assertEquals("Byte Benders", teamCertificate.getTeamName());
        assertEquals(CertificateSendStatus.PENDING, created.getSendStatus());
    }

    @Test
    void updatesTeamCertificateFromTeamRequest() {
        Event event = TeamEvent.builder().id(1).title("Hackathon").build();
        TeamCertificate certificate = TeamCertificate.builder()
                .id(12L)
                .recipientName("Ada")
                .recipientEmail("ada@example.com")
                .event(event)
                .teamName("Old Name")
                .build();
        TeamCertificateUpdateRequest request = TeamCertificateUpdateRequest.builder()
                .recipientName("Ada Lovelace")
                .recipientEmail("ada@example.com")
                .eventId(1)
                .teamName("Byte Benders")
                .build();

        when(certificateRepository.findById(12L)).thenReturn(Optional.of(certificate));
        when(eventService.findById(1)).thenReturn(event);
        when(certificateRepository.save(certificate)).thenReturn(certificate);

        Certificate updated = certificateService.updateCertificate(12L, request);

        assertInstanceOf(TeamCertificate.class, updated);
        assertEquals("Ada Lovelace", updated.getRecipientName());
        assertEquals("Byte Benders", certificate.getTeamName());
    }

    @Test
    void rejectsUpdateRequestForDifferentCertificateSubtype() {
        Event event = IndividualEvent.builder().id(1).title("Ideathon").build();
        Certificate certificate = IndividualCertificate.builder()
                .id(12L)
                .recipientName("Ada")
                .recipientEmail("ada@example.com")
                .event(event)
                .build();
        TeamCertificateUpdateRequest request = TeamCertificateUpdateRequest.builder()
                .recipientName("Ada")
                .recipientEmail("ada@example.com")
                .eventId(1)
                .teamName("Byte Benders")
                .build();

        when(certificateRepository.findById(12L)).thenReturn(Optional.of(certificate));
        when(eventService.findById(1)).thenReturn(event);

        AcmException exception = assertThrows(AcmException.class,
                () -> certificateService.updateCertificate(12L, request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        verify(certificateRepository, never()).save(any());
    }

    @Test
    void replacesUnsentCertificatesAndResetsTheirSendState() {
        Certificate draft = IndividualCertificate.builder()
                .recipientEmail("ada@example.com")
                .sendStatus(CertificateSendStatus.FAILED)
                .sendError("smtp timeout")
                .lastAttemptAt(LocalDateTime.now())
                .build();

        when(certificateRepository.deleteByEventIdAndSendStatusIn(eq(1),
                eq(List.of(CertificateSendStatus.PENDING, CertificateSendStatus.FAILED)))).thenReturn(3L);
        when(certificateRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<Certificate> created = certificateService.replaceUnsentCertificates(1, List.of(draft));

        assertEquals(1, created.size());
        assertEquals(CertificateSendStatus.PENDING, draft.getSendStatus());
        assertNull(draft.getSendError());
        assertNull(draft.getLastAttemptAt());
        verify(certificateRepository).deleteByEventIdAndSendStatusIn(1,
                List.of(CertificateSendStatus.PENDING, CertificateSendStatus.FAILED));
        verify(certificateRepository).save(draft);
    }

    @Test
    void replaceSkipsRecipientsThatWereAlreadySent() {
        Certificate alreadySent = IndividualCertificate.builder()
                .recipientEmail("sent@example.com")
                .sendStatus(CertificateSendStatus.PENDING)
                .build();

        when(certificateRepository.deleteByEventIdAndSendStatusIn(eq(1),
                eq(List.of(CertificateSendStatus.PENDING, CertificateSendStatus.FAILED)))).thenReturn(0L);
        when(certificateRepository.existsByRecipientEmailAndEventIdAndSendStatus(
                "sent@example.com", 1, CertificateSendStatus.SENT)).thenReturn(true);

        List<Certificate> created = certificateService.replaceUnsentCertificates(1, List.of(alreadySent));

        assertEquals(0, created.size());
        verify(certificateRepository, never()).save(any());
    }

    @Test
    void createRejectsDuplicateRecipientInEvent() {
        CertificateRequest request = CertificateRequest.builder()
                .recipientName("Ada")
                .recipientEmail("ada@example.com")
                .eventId(1)
                .build();

        when(certificateRepository.existsByRecipientEmailAndEventId("ada@example.com", 1)).thenReturn(true);

        AcmException exception = assertThrows(AcmException.class, () -> certificateService.create(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verify(certificateRepository, never()).save(any());
    }

    @Test
    void createRunsBeanValidationBeforePersisting() {
        Event event = IndividualEvent.builder().id(1).title("Ideathon").build();
        CertificateRequest request = CertificateRequest.builder()
                .recipientName("Ada")
                .recipientEmail("not-an-email")
                .eventId(1)
                .build();

        when(eventService.findCertificateEventReference(1))
                .thenReturn(new EventService.CertificateEventReference(event, false));
        when(certificateRepository.existsByRecipientEmailAndEventId("not-an-email", 1)).thenReturn(false);

        AcmException exception = assertThrows(AcmException.class, () -> certificateService.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertTrue(exception.getMessage().contains("recipientEmail"));
        verify(certificateRepository, never()).save(any());
    }

    @Test
    void createTranslatesUniqueIndexViolationToConflict() {
        Event event = IndividualEvent.builder().id(1).title("Ideathon").build();
        CertificateRequest request = CertificateRequest.builder()
                .recipientName("Ada")
                .recipientEmail("ada@example.com")
                .eventId(1)
                .build();

        when(eventService.findCertificateEventReference(1))
                .thenReturn(new EventService.CertificateEventReference(event, false));
        when(certificateRepository.existsByRecipientEmailAndEventId("ada@example.com", 1)).thenReturn(false);
        when(certificateRepository.save(any())).thenThrow(new DataIntegrityViolationException("duplicate key"));

        AcmException exception = assertThrows(AcmException.class, () -> certificateService.create(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
    }
}
