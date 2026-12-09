package com.pecacm.backend.services;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.enums.CertificateType;
import com.pecacm.backend.exception.CertificateImportException;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CertificateCsvServiceTest {

    private final CertificateCsvService service = new CertificateCsvService(null);

    private Event individualEvent() {
        return Event.builder().id(1).title("Ideathon").build();
    }

    private Event teamEvent(Integer teamSize) {
        return Event.builder().id(2).title("Hackathon").isTeamEvent(true).teamSize(teamSize).build();
    }

    @Test
    void parsesIndividualCsvWithHeaderAndOptionalColumns() {
        String csv = "Name,Email,Type,Photo URL\n"
                + "Ada Lovelace,ada@example.com,WINNER_1ST,https://example.com/ada.png\n"
                + "Alan Turing,alan@example.com\n";

        List<Certificate> certificates = service.parseCertificates(individualEvent(), new StringReader(csv));

        assertEquals(2, certificates.size());

        Certificate ada = certificates.get(0);
        assertEquals("Ada Lovelace", ada.getRecipientName());
        assertEquals("ada@example.com", ada.getRecipientEmail());
        assertEquals(CertificateType.WINNER_1ST, ada.getCertificateType());
        assertEquals("https://example.com/ada.png", ada.getPhotoUrl());
        assertNull(ada.getTeamName());

        Certificate alan = certificates.get(1);
        assertEquals(CertificateType.PARTICIPATION, alan.getCertificateType());
        assertNull(alan.getPhotoUrl());
    }

    @Test
    void parsesCsvWithoutHeader() {
        String csv = "Grace Hopper,grace@example.com,APPRECIATION\n";

        List<Certificate> certificates = service.parseCertificates(individualEvent(), new StringReader(csv));

        assertEquals(1, certificates.size());
        assertEquals("Grace Hopper", certificates.get(0).getRecipientName());
        assertEquals(CertificateType.APPRECIATION, certificates.get(0).getCertificateType());
    }

    @Test
    void generatesOneCertificatePerTeamMember() {
        String csv = "Team Name,Member Names,Emails,Type\n"
                + "Byte Benders,Ada;Alan;Grace,ada@example.com;alan@example.com;grace@example.com,WINNER_1ST\n";

        List<Certificate> certificates = service.parseCertificates(teamEvent(3), new StringReader(csv));

        assertEquals(3, certificates.size());
        assertTrue(certificates.stream().allMatch(c -> "Byte Benders".equals(c.getTeamName())));
        assertTrue(certificates.stream().allMatch(c -> c.getCertificateType() == CertificateType.WINNER_1ST));
        assertEquals(List.of("Ada", "Alan", "Grace"),
                certificates.stream().map(Certificate::getRecipientName).toList());
        assertEquals(List.of("ada@example.com", "alan@example.com", "grace@example.com"),
                certificates.stream().map(Certificate::getRecipientEmail).toList());
    }

    @Test
    void teamPhotosCanBeSharedOrPerMember() {
        String shared = "Team,Ada;Alan,a@example.com;b@example.com,PARTICIPATION,https://example.com/team.png\n";
        List<Certificate> sharedPhotos = service.parseCertificates(teamEvent(2), new StringReader(shared));
        assertTrue(sharedPhotos.stream().allMatch(c -> "https://example.com/team.png".equals(c.getPhotoUrl())));

        String perMember = "Team,Ada;Alan,a@example.com;b@example.com,PARTICIPATION,https://example.com/a.png;https://example.com/b.png\n";
        List<Certificate> perMemberPhotos = service.parseCertificates(teamEvent(2), new StringReader(perMember));
        assertEquals("https://example.com/a.png", perMemberPhotos.get(0).getPhotoUrl());
        assertEquals("https://example.com/b.png", perMemberPhotos.get(1).getPhotoUrl());
    }

    @Test
    void rejectsTeamWithMismatchedMemberAndEmailCounts() {
        String csv = "Team,Ada;Alan,a@example.com\n";

        CertificateImportException exception = assertThrows(CertificateImportException.class,
                () -> service.parseCertificates(teamEvent(2), new StringReader(csv)));

        assertTrue(exception.getMessage().contains("2 member(s) but 1 email address(es)"));
    }

    @Test
    void rejectsTeamThatDoesNotMatchConfiguredTeamSize() {
        String csv = "Team,Ada;Alan,a@example.com;b@example.com\n";

        CertificateImportException exception = assertThrows(CertificateImportException.class,
                () -> service.parseCertificates(teamEvent(3), new StringReader(csv)));

        assertTrue(exception.getMessage().contains("configured for teams of 3"));
    }

    @Test
    void rejectsInvalidEmail() {
        String csv = "Ada,not-an-email\n";

        CertificateImportException exception = assertThrows(CertificateImportException.class,
                () -> service.parseCertificates(individualEvent(), new StringReader(csv)));

        assertTrue(exception.getMessage().contains("not a valid email"));
    }

    @Test
    void rejectsUnknownCertificateType() {
        String csv = "Ada,ada@example.com,gold-star\n";

        CertificateImportException exception = assertThrows(CertificateImportException.class,
                () -> service.parseCertificates(individualEvent(), new StringReader(csv)));

        assertTrue(exception.getMessage().contains("Unknown certificate type"));
    }

    @Test
    void rejectsEmptyCsv() {
        assertThrows(CertificateImportException.class,
                () -> service.parseCertificates(individualEvent(), new StringReader("Name,Email\n")));
    }
}
