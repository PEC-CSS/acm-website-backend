package com.pecacm.backend.util;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.enums.CertificateType;
import com.pecacm.backend.exception.CertificateImportException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CertificateCsvParserTest {

    @Test
    void parsesIndividualCsvWithHeaderAndOptionalColumns() {
        String csv = "Name,Email,Type,Photo URL\n"
                + "Ada Lovelace,ada@example.com,WINNER_1ST,https://example.com/ada.png\n"
                + "Alan Turing,alan@example.com\n";

        List<Certificate> certificates = parse(csv, false, null);

        assertEquals(2, certificates.size());

        Certificate ada = certificates.get(0);
        assertEquals("Ada Lovelace", ada.getRecipientName());
        assertEquals("ada@example.com", ada.getRecipientEmail());
        assertEquals(CertificateType.WINNER_1ST, ada.getCertificateType());
        assertEquals("https://example.com/ada.png", ada.getPhotoUrl());
        assertTrue(ada instanceof IndividualCertificate);
        assertNull(ada.getEvent());

        Certificate alan = certificates.get(1);
        assertEquals(CertificateType.PARTICIPATION, alan.getCertificateType());
        assertNull(alan.getPhotoUrl());
    }

    @Test
    void parsesCsvWithoutHeader() {
        String csv = "Grace Hopper,grace@example.com,APPRECIATION\n";

        List<Certificate> certificates = parse(csv, false, null);

        assertEquals(1, certificates.size());
        assertEquals("Grace Hopper", certificates.get(0).getRecipientName());
        assertEquals(CertificateType.APPRECIATION, certificates.get(0).getCertificateType());
    }

    @Test
    void generatesOneCertificatePerTeamMember() {
        String csv = "Team Name,Member Names,Emails,Type\n"
                + "Byte Benders,Ada;Alan;Grace,ada@example.com;alan@example.com;grace@example.com,WINNER_1ST\n";

        List<Certificate> certificates = parse(csv, true, 3);

        assertEquals(3, certificates.size());
        assertTrue(certificates.stream().allMatch(c -> c instanceof TeamCertificate teamCertificate
                && "Byte Benders".equals(teamCertificate.getTeamName())));
        assertTrue(certificates.stream().allMatch(c -> c.getCertificateType() == CertificateType.WINNER_1ST));
        assertEquals(List.of("Ada", "Alan", "Grace"),
                certificates.stream().map(Certificate::getRecipientName).toList());
        assertEquals(List.of("ada@example.com", "alan@example.com", "grace@example.com"),
                certificates.stream().map(Certificate::getRecipientEmail).toList());
    }

    @Test
    void teamPhotosCanBeSharedOrPerMember() {
        String shared = "Team,Ada;Alan,a@example.com;b@example.com,PARTICIPATION,https://example.com/team.png\n";
        List<Certificate> sharedPhotos = parse(shared, true, 2);
        assertTrue(sharedPhotos.stream().allMatch(c -> "https://example.com/team.png".equals(c.getPhotoUrl())));

        String perMember = "Team,Ada;Alan,a@example.com;b@example.com,PARTICIPATION,https://example.com/a.png;https://example.com/b.png\n";
        List<Certificate> perMemberPhotos = parse(perMember, true, 2);
        assertEquals("https://example.com/a.png", perMemberPhotos.get(0).getPhotoUrl());
        assertEquals("https://example.com/b.png", perMemberPhotos.get(1).getPhotoUrl());
    }

    @Test
    void rejectsTeamWithMismatchedMemberAndEmailCounts() {
        String csv = "Team,Ada;Alan,a@example.com\n";

        CertificateImportException exception = assertThrows(CertificateImportException.class,
                () -> parse(csv, true, 2));

        assertTrue(exception.getMessage().contains("2 member(s) but 1 email address(es)"));
    }

    @Test
    void rejectsTeamThatDoesNotMatchConfiguredTeamSize() {
        String csv = "Team,Ada;Alan,a@example.com;b@example.com\n";

        CertificateImportException exception = assertThrows(CertificateImportException.class,
                () -> parse(csv, true, 3));

        assertTrue(exception.getMessage().contains("configured for teams of 3"));
    }

    @Test
    void acceptsAnyTeamSizeWhenNoneIsConfigured() {
        String csv = "Team,Ada;Alan,a@example.com;b@example.com\n";

        assertEquals(2, parse(csv, true, null).size());
    }

    @Test
    void rejectsInvalidEmail() {
        String csv = "Ada,not-an-email\n";

        CertificateImportException exception = assertThrows(CertificateImportException.class,
                () -> parse(csv, false, null));

        assertTrue(exception.getMessage().contains("Not a valid email"));
    }

    @Test
    void rejectsUnknownCertificateType() {
        String csv = "Ada,ada@example.com,gold-star\n";

        CertificateImportException exception = assertThrows(CertificateImportException.class,
                () -> parse(csv, false, null));

        assertTrue(exception.getMessage().contains("Unknown certificate type"));
    }

    @Test
    void rejectsEmptyCsv() {
        assertThrows(CertificateImportException.class,
                () -> parse("Name,Email\n", false, null));
    }

    @Test
    void storedFormatRoundTripsTeamNameAndIssueDate() throws Exception {
        List<Certificate> original = List.of(TeamCertificate.builder()
                .recipientName("Ada Lovelace")
                .recipientEmail("ada@example.com")
                .certificateType(CertificateType.WINNER_1ST)
                .teamName("Byte Benders")
                .photoUrl("https://example.com/ada.png")
                .issueDate("2026-01-02")
                .build());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CertificateCsvParser.writeStored(original, out);

        List<Certificate> restored = CertificateCsvParser.parseStored(
                new ByteArrayInputStream(out.toByteArray()));

        assertEquals(1, restored.size());
        Certificate certificate = restored.get(0);
        assertEquals("Ada Lovelace", certificate.getRecipientName());
        assertEquals("ada@example.com", certificate.getRecipientEmail());
        assertEquals(CertificateType.WINNER_1ST, certificate.getCertificateType());
        assertEquals("Byte Benders", ((TeamCertificate) certificate).getTeamName());
        assertEquals("https://example.com/ada.png", certificate.getPhotoUrl());
        assertEquals("2026-01-02", certificate.getIssueDate());
        assertNull(certificate.getEvent());
    }

    private List<Certificate> parse(String csv, boolean teamEvent, Integer teamSize) {
        Event event = teamEvent
                ? TeamEvent.builder().teamSize(teamSize).build()
                : IndividualEvent.builder().build();
        return CertificateCsvParserFactory.create(stream(csv), event).parse();
    }

    private InputStream stream(String csv) {
        return new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8));
    }
}
