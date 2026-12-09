package com.pecacm.backend.services;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.enums.CertificateType;
import com.pecacm.backend.exception.CertificateImportException;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Parses certificate CSV files for both individual and team events.
 *
 * <p>Individual rows: {@code Name, Email, [Type], [Photo URL]}</p>
 * <p>Team rows: {@code Team Name, Member Names (;), Emails (;), [Type], [Photo URL(s) (;)]}</p>
 *
 * <p>The Type and photo columns are optional. Every team member gets their own
 * certificate, carrying both the member name and the team name.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CertificateCsvService {

    private final CertificateService certificateService;

    public ImportResult importCertificates(Event event, InputStream csvStream) {
        List<Certificate> drafts = parseCertificates(event,
                new InputStreamReader(csvStream, StandardCharsets.UTF_8));

        List<Certificate> created = new ArrayList<>();
        int skipped = 0;
        for (Certificate draft : drafts) {
            if (certificateService.existsByEmailAndEvent(draft.getRecipientEmail(), event.getId())) {
                skipped++;
                continue;
            }
            created.add(certificateService.createCertificate(draft));
        }
        return new ImportResult(created, skipped);
    }

    /**
     * Parses and validates every row before anything is persisted. Invalid rows
     * are collected and reported together in a {@link CertificateImportException}.
     */
    public List<Certificate> parseCertificates(Event event, Reader reader) {
        List<Certificate> drafts = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        try (CSVReader csv = new CSVReader(reader)) {
            String[] row;
            int line = 0;
            boolean firstRow = true;

            while ((row = csv.readNext()) != null) {
                line++;
                if (isBlankRow(row)) {
                    continue;
                }
                if (firstRow && isHeaderRow(row)) {
                    firstRow = false;
                    continue;
                }
                firstRow = false;

                try {
                    drafts.addAll(parseRow(event, row));
                } catch (IllegalArgumentException e) {
                    errors.add("Row " + line + ": " + e.getMessage());
                }
            }
        } catch (IOException | CsvValidationException e) {
            throw new CertificateImportException("Unable to read CSV: " + e.getMessage(), List.of());
        }

        if (!errors.isEmpty()) {
            throw new CertificateImportException("CSV contains " + errors.size() + " invalid row(s).", errors);
        }
        if (drafts.isEmpty()) {
            throw new CertificateImportException("CSV did not contain any certificate rows.", List.of());
        }
        return drafts;
    }

    private List<Certificate> parseRow(Event event, String[] row) {
        return event.isTeamEvent() ? parseTeamRow(event, row) : List.of(parseIndividualRow(event, row));
    }

    private Certificate parseIndividualRow(Event event, String[] row) {
        if (row.length < 2) {
            throw new IllegalArgumentException("expected at least Name, Email.");
        }

        String name = cell(row, 0);
        String email = cell(row, 1);
        validateName(name);
        validateEmail(email);

        CertificateType type = CertificateType.fromCsvValue(cell(row, 2));
        String photoUrl = cell(row, 3);

        return certificateBuilder(event, name, email, type, photoUrl, null).build();
    }

    private List<Certificate> parseTeamRow(Event event, String[] row) {
        if (row.length < 3) {
            throw new IllegalArgumentException("expected Team Name, Member Names, Emails.");
        }

        String teamName = cell(row, 0);
        if (teamName.isEmpty()) {
            throw new IllegalArgumentException("team name is required.");
        }

        List<String> members = splitSemicolon(cell(row, 1));
        List<String> emails = splitSemicolon(cell(row, 2));

        if (members.isEmpty()) {
            throw new IllegalArgumentException("team '" + teamName + "' has no member names.");
        }
        if (members.size() != emails.size()) {
            throw new IllegalArgumentException("team '" + teamName + "' has " + members.size()
                    + " member(s) but " + emails.size() + " email address(es).");
        }
        if (event.getTeamSize() != null && members.size() != event.getTeamSize()) {
            throw new IllegalArgumentException("team '" + teamName + "' has " + members.size()
                    + " member(s) but this event is configured for teams of " + event.getTeamSize() + ".");
        }

        CertificateType type = CertificateType.fromCsvValue(cell(row, 3));
        List<String> photos = splitSemicolon(cell(row, 4));
        if (photos.size() > 1 && photos.size() != members.size()) {
            throw new IllegalArgumentException("team '" + teamName + "' has " + photos.size()
                    + " photo URL(s) but " + members.size() + " member(s). Provide one photo or one per member.");
        }

        List<Certificate> certificates = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            String member = members.get(i);
            String email = emails.get(i);
            validateName(member);
            validateEmail(email);

            String photoUrl = photos.isEmpty() ? null : photos.size() == 1 ? photos.get(0) : photos.get(i);
            certificates.add(certificateBuilder(event, member, email, type, photoUrl, teamName).build());
        }
        return certificates;
    }

    private Certificate.CertificateBuilder certificateBuilder(Event event, String name, String email,
                                                               CertificateType type, String photoUrl, String teamName) {
        return Certificate.builder()
                .recipientName(name)
                .recipientEmail(email)
                .event(event)
                .issueDate(LocalDate.now().toString())
                .certificateType(type)
                .teamName(teamName)
                .photoUrl(blankToNull(photoUrl));
    }

    private void validateName(String name) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("recipient name is required.");
        }
    }

    private void validateEmail(String email) {
        if (email == null || !email.matches("^[^@\\s]+@[^@\\s]+$")) {
            throw new IllegalArgumentException("'" + email + "' is not a valid email address.");
        }
    }

    private List<String> splitSemicolon(String value) {
        List<String> parts = new ArrayList<>();
        if (value == null) {
            return parts;
        }
        for (String part : value.split(";")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                parts.add(trimmed);
            }
        }
        return parts;
    }

    private String cell(String[] row, int index) {
        return index < row.length && row[index] != null ? row[index].trim() : "";
    }

    private boolean isBlankRow(String[] row) {
        for (String cell : row) {
            if (cell != null && !cell.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private boolean isHeaderRow(String[] row) {
        String first = row.length == 0 || row[0] == null ? "" : row[0].trim().toLowerCase(Locale.ROOT);
        String second = row.length < 2 || row[1] == null ? "" : row[1].trim().toLowerCase(Locale.ROOT);

        if (first.equals("name") || first.equals("team name")
                || first.equals("member name") || first.equals("member names")) {
            return true;
        }
        // "Team" alone is only a header when the next column describes members;
        // otherwise it is a legitimate team name.
        return first.equals("team") && second.contains("member");
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record ImportResult(List<Certificate> created, int skipped) {
    }
}
