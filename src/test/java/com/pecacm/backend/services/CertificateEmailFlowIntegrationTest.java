package com.pecacm.backend.services;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.enums.CertificateSendStatus;
import com.pecacm.backend.repository.UserRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CertificateEmailFlowIntegrationTest {

    @Mock
    private TemplateGeneratorService templateGeneratorService;
    @Mock
    private JavaMailSender mailSender;
    @Mock
    private CertificateService certificateService;
    @Mock
    private MassMailLockService lockService;
    @Mock
    private ExternalCertificateStore externalCertificateStore;
    @Mock
    private UserRepository userRepository;
    @Mock
    private EventService eventService;

    private CertificateCsvService certificateCsvService;
    private MassMailWorker massMailWorker;
    private MassMailService massMailService;

    @BeforeEach
    void setUp() {
        certificateCsvService = new CertificateCsvService(
                certificateService, eventService, lockService, userRepository, externalCertificateStore);
        massMailWorker = new MassMailWorker(
                templateGeneratorService, mailSender, certificateService, lockService, externalCertificateStore);
        ReflectionTestUtils.setField(massMailWorker, "fromEmail", "acm@example.com");
        ReflectionTestUtils.setField(massMailWorker, "mailPassword", "app-password");
        massMailService = new MassMailService(
                eventService, certificateService, externalCertificateStore, massMailWorker);
    }

    @Test
    void sendsIndividualCertificatesFromCsv() throws Exception {
        Event event = IndividualEvent.builder()
                .id(2)
                .title("Demo Individual Certificate Event")
                .build();
        String csv = "Name,Email,Type\n"
                + "Ayush Alok Dubey,ayushalokdubey@gmail.com,PARTICIPATION\n"
                + "Ayush Dubey,ayushdubey.bt24cse@pec.edu.in,PARTICIPATION\n";

        when(lockService.tryAcquire(2)).thenReturn(true);
        when(userRepository.findAllByEmail(anyList())).thenReturn(List.of(
                user("Ayush Alok Dubey", "ayushalokdubey@gmail.com"),
                user("Ayush Dubey", "ayushdubey.bt24cse@pec.edu.in")));
        when(certificateService.replaceUnsentCertificates(eq(2), anyList()))
                .thenAnswer(invocation -> invocation.getArgument(1));

        CertificateCsvService.ImportResult importResult = certificateCsvService.importCertificates(event, stream(csv));
        List<Certificate> drafts = importResult.created();
        assertEquals(2, drafts.size());
        assignIds(drafts);

        when(eventService.findById(2)).thenReturn(event);
        when(certificateService.findByEventId(2)).thenReturn(drafts);
        when(externalCertificateStore.load(2, event)).thenReturn(List.of());
        when(templateGeneratorService.generateCertificatePdf(any(Certificate.class)))
                .thenReturn(new byte[] {1});
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(Session.getInstance(new Properties())));

        int queued = massMailService.sendCertificatesForEvent(2);

        assertEquals(2, queued);
        verify(mailSender, times(2)).send(any(MimeMessage.class));
        verify(certificateService, times(2)).markAsSent(anyLong());
        // import: acquire + release, then mass mail: acquire + release
        verify(lockService, times(2)).release(2);
    }

    @Test
    void sendsTeamCertificatesFromCsv() {
        Event event = TeamEvent.builder()
                .id(3)
                .title("Demo Team Certificate Event")
                .teamSize(2)
                .build();
        String csv = "Team Name,Members,Emails,Type\n"
                + "Team Alpha,Ayush Alok Dubey;Ayush Dubey,ayushalokdubey@gmail.com;ayushdubey.bt24cse@pec.edu.in,PARTICIPATION\n"
                + "Team Beta,IITM Student;Dummy Ayush,24f2004275@ds.study.iitm.ac.in;dummyayush2006@gmail.com,PARTICIPATION\n";

        when(lockService.tryAcquire(3)).thenReturn(true);
        when(userRepository.findAllByEmail(anyList())).thenReturn(List.of(
                user("Ayush Alok Dubey", "ayushalokdubey@gmail.com"),
                user("Ayush Dubey", "ayushdubey.bt24cse@pec.edu.in"),
                user("IITM Student", "24f2004275@ds.study.iitm.ac.in"),
                user("Dummy Ayush", "dummyayush2006@gmail.com")));
        when(certificateService.replaceUnsentCertificates(eq(3), anyList()))
                .thenAnswer(invocation -> invocation.getArgument(1));

        CertificateCsvService.ImportResult importResult = certificateCsvService.importCertificates(event, stream(csv));
        List<Certificate> drafts = importResult.created();
        assertEquals(4, drafts.size());
        assignIds(drafts);

        when(eventService.findById(3)).thenReturn(event);
        when(certificateService.findByEventId(3)).thenReturn(drafts);
        when(externalCertificateStore.load(3, event)).thenReturn(List.of());
        when(templateGeneratorService.generateCertificatePdf(any(Certificate.class)))
                .thenReturn(new byte[] {1});
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(Session.getInstance(new Properties())));

        int queued = massMailService.sendCertificatesForEvent(3);

        assertEquals(4, queued);
        verify(mailSender, times(4)).send(any(MimeMessage.class));
        verify(certificateService, times(4)).markAsSent(anyLong());
        // import: acquire + release, then mass mail: acquire + release
        verify(lockService, times(2)).release(3);
    }

    @Test
    void doesNotResendAlreadySentCertificatesAfterCsvSend() throws Exception {
        Event event = IndividualEvent.builder()
                .id(2)
                .title("Demo Individual Certificate Event")
                .build();
        String csv = "Name,Email,Type\n"
                + "Ayush Alok Dubey,ayushalokdubey@gmail.com,PARTICIPATION\n"
                + "Ayush Dubey,ayushdubey.bt24cse@pec.edu.in,PARTICIPATION\n";

        when(lockService.tryAcquire(2)).thenReturn(true);
        when(userRepository.findAllByEmail(anyList())).thenReturn(List.of(
                user("Ayush Alok Dubey", "ayushalokdubey@gmail.com"),
                user("Ayush Dubey", "ayushdubey.bt24cse@pec.edu.in")));
        when(certificateService.replaceUnsentCertificates(eq(2), anyList()))
                .thenAnswer(invocation -> invocation.getArgument(1));

        CertificateCsvService.ImportResult importResult = certificateCsvService.importCertificates(event, stream(csv));
        List<Certificate> drafts = importResult.created();
        assignIds(drafts);

        when(eventService.findById(2)).thenReturn(event);
        when(certificateService.findByEventId(2)).thenReturn(drafts);
        when(externalCertificateStore.load(2, event)).thenReturn(List.of());
        when(templateGeneratorService.generateCertificatePdf(any(Certificate.class)))
                .thenReturn(new byte[] {1});
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        // The real update is a bulk JPA write, so simulate the persisted SENT
        // state through isSent(...) instead of mutating the in-memory entity.
        Set<Long> sentIds = new HashSet<>();
        doAnswer(invocation -> {
            sentIds.add(invocation.getArgument(0));
            return null;
        }).when(certificateService).markAsSent(anyLong());
        when(certificateService.isSent(anyLong()))
                .thenAnswer(invocation -> sentIds.contains(invocation.getArgument(0)));

        massMailService.sendCertificatesForEvent(2);
        massMailService.sendCertificatesForEvent(2);

        verify(mailSender, times(2)).send(any(MimeMessage.class));
        verify(certificateService, times(2)).markAsSent(anyLong());
        // import: acquire + release, run 1: acquire + release, run 2: acquire + release
        verify(lockService, times(3)).release(2);
    }

    @Test
    void doesNotResendAlreadySentCertificatesAfterDbSend() {
        Event event = IndividualEvent.builder()
                .id(2)
                .title("Demo Individual Certificate Event")
                .build();
        List<Certificate> drafts = List.of(
                IndividualCertificate.builder()
                        .id(1L)
                        .recipientName("Ayush Alok Dubey")
                        .recipientEmail("ayushalokdubey@gmail.com")
                        .sendStatus(CertificateSendStatus.PENDING)
                        .event(event)
                        .build(),
                IndividualCertificate.builder()
                        .id(2L)
                        .recipientName("Ayush Dubey")
                        .recipientEmail("ayushdubey.bt24cse@pec.edu.in")
                        .sendStatus(CertificateSendStatus.PENDING)
                        .event(event)
                        .build());

        when(eventService.findById(2)).thenReturn(event);
        when(certificateService.findByEventId(2)).thenReturn(drafts);
        when(externalCertificateStore.load(2, event)).thenReturn(List.of());
        when(lockService.tryAcquire(2)).thenReturn(true);
        when(templateGeneratorService.generateCertificatePdf(any(Certificate.class)))
                .thenReturn(new byte[] {1});
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        // The real update is a bulk JPA write, so simulate the persisted SENT
        // state through isSent(...) instead of mutating the in-memory entity.
        Set<Long> sentIds = new HashSet<>();
        doAnswer(invocation -> {
            sentIds.add(invocation.getArgument(0));
            return null;
        }).when(certificateService).markAsSent(anyLong());
        when(certificateService.isSent(anyLong()))
                .thenAnswer(invocation -> sentIds.contains(invocation.getArgument(0)));

        massMailService.sendCertificatesForEvent(2);
        massMailService.sendCertificatesForEvent(2);

        verify(mailSender, times(2)).send(any(MimeMessage.class));
        verify(certificateService, times(2)).markAsSent(anyLong());
        verify(lockService, times(2)).release(2);
    }

    private void assignIds(List<Certificate> certificates) {
        for (int i = 0; i < certificates.size(); i++) {
            certificates.get(i).setId((long) i + 1);
        }
    }

    private User user(String name, String email) {
        return User.builder().name(name).email(email).build();
    }

    private InputStream stream(String csv) {
        return new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8));
    }
}
