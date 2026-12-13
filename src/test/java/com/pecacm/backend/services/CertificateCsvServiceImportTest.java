package com.pecacm.backend.services;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.exception.CertificateCsvUploadException;
import com.pecacm.backend.exception.CertificateImportException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CertificateCsvServiceImportTest {

    @Mock
    private CertificateService certificateService;

    @Mock
    private EventService eventService;

    @Mock
    private MassMailLockService massMailLockService;

    private CertificateCsvService service;

    @BeforeEach
    void setUp() {
        service = new CertificateCsvService(certificateService, eventService, massMailLockService);
    }

    @Test
    void storesEveryRecipientAsACertificateRow() {
        Event event = event();
        String csv = "Name,Email\n"
                + "Ada Lovelace,ada@example.com\n"
                + "External Person,external@example.com\n";

        when(massMailLockService.tryAcquire(1)).thenReturn(true);
        when(certificateService.replaceUnsentCertificates(eq(1), anyList()))
                .thenAnswer(invocation -> invocation.getArgument(1));

        CertificateCsvService.ImportResult result = service.importCertificates(event, stream(csv));

        assertEquals(2, result.created().size());
        assertEquals(0, result.skipped());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Certificate>> stored = ArgumentCaptor.forClass(List.class);
        verify(certificateService).replaceUnsentCertificates(eq(1), stored.capture());
        assertEquals(List.of("ada@example.com", "external@example.com"),
                stored.getValue().stream().map(Certificate::getRecipientEmail).toList());
        verify(massMailLockService).release(1);
    }

    @Test
    void rejectsDuplicateRecipientEmails() {
        Event event = event();
        String csv = "Name,Email\n"
                + "Ada Lovelace,ada@example.com\n"
                + "Alan Turing,alan@example.com\n"
                + "Ada Again,ada@example.com\n";

        when(massMailLockService.tryAcquire(1)).thenReturn(true);

        CertificateImportException exception = assertThrows(CertificateImportException.class,
                () -> service.importCertificates(event, stream(csv)));

        assertTrue(exception.getMessage().contains("ada@example.com"));
        verify(certificateService, never()).replaceUnsentCertificates(eq(1), anyList());
        verify(massMailLockService).release(1);
    }

    @Test
    void skipsRecipientsThatWereAlreadySent() {
        Event event = event();
        String csv = "Name,Email\nAda,ada@example.com\n";

        when(massMailLockService.tryAcquire(1)).thenReturn(true);
        when(certificateService.replaceUnsentCertificates(eq(1), anyList())).thenReturn(List.of());

        CertificateCsvService.ImportResult result = service.importCertificates(event, stream(csv));

        assertEquals(0, result.created().size());
        assertEquals(1, result.skipped());
    }

    @Test
    void rejectsUploadWhileMailingIsInProgress() {
        Event event = event();

        when(massMailLockService.tryAcquire(1)).thenReturn(false);

        assertThrows(AcmException.class,
                () -> service.importCertificates(event, stream("Name,Email\nAda,ada@example.com\n")));

        verifyNoInteractions(certificateService);
        verify(massMailLockService, never()).release(any());
    }

    @Test
    void wrapsFileReadFailureAsCertificateCsvUploadException() {
        when(eventService.findById(1)).thenReturn(event());
        MockMultipartFile unreadableFile = new MockMultipartFile(
                "file", "certificates.csv", "text/csv", new byte[0]) {
            @Override
            public InputStream getInputStream() throws IOException {
                throw new IOException("disk failure");
            }
        };

        CertificateCsvUploadException exception = assertThrows(CertificateCsvUploadException.class,
                () -> service.importCertificates(1, unreadableFile));

        assertEquals("Error processing CSV upload", exception.getMessage());
        assertEquals("disk failure", exception.getCause().getMessage());
        verify(eventService).findById(1);
        verifyNoInteractions(massMailLockService);
    }

    private InputStream stream(String csv) {
        return new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8));
    }

    private Event event() {
        return Event.builder().id(1).title("Ideathon").build();
    }
}
