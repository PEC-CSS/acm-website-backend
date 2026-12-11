package com.pecacm.backend.util;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.enums.CertificateType;
import com.pecacm.backend.exception.CertificateImportException;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvValidationException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;


public abstract class CertificateCsvParser {

    protected static final String[] STORED_HEADER = {"Name", "Email", "Type", "Photo URL", "Team Name", "Issue Date"};
    protected static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();
    private static final String RECIPIENT_NAME_FIELD = "recipientName";
    private static final String RECIPIENT_EMAIL_FIELD = "recipientEmail";

    public abstract List<Certificate> parse();


    public static void writeStored(List<Certificate> certificates, OutputStream out) throws IOException {
        try (CSVWriter csv = new CSVWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8))) {
            csv.writeNext(STORED_HEADER);
            for (Certificate certificate : certificates) {
                csv.writeNext(new String[]{
                        nullToEmpty(certificate.getRecipientName()),
                        nullToEmpty(certificate.getRecipientEmail()),
                        certificate.getCertificateType() == null ? "" : certificate.getCertificateType().name(),
                        nullToEmpty(certificate.getPhotoUrl()),
                        nullToEmpty(teamName(certificate)),
                        nullToEmpty(certificate.getIssueDate())
                });
            }
        }
    }

    public static List<Certificate> parseStored(InputStream in) {
        List<Certificate> certificates = new ArrayList<>();

        try (CSVReader csv = new CSVReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            csv.readNext(); // header
            String[] row;
            int line = 1;

            while ((row = csv.readNext()) != null) {
                line++;
                if (isBlankRow(row)) {
                    continue;
                }

                try {
                    String recipientName = cell(row, 0);
                    String recipientEmail = cell(row, 1);
                    CertificateType certificateType = CertificateType.fromCsvValue(cell(row, 2));
                    String photoUrl = blankToNull(cell(row, 3));
                    String teamName = blankToNull(cell(row, 4));
                    String issueDate = blankToNull(cell(row, 5));
                    Certificate certificate = teamName == null
                            ? IndividualCertificate.builder()
                                    .recipientName(recipientName)
                                    .recipientEmail(recipientEmail)
                                    .certificateType(certificateType)
                                    .photoUrl(photoUrl)
                                    .issueDate(issueDate)
                                    .build()
                            : TeamCertificate.builder()
                                    .recipientName(recipientName)
                                    .recipientEmail(recipientEmail)
                                    .certificateType(certificateType)
                                    .photoUrl(photoUrl)
                                    .teamName(teamName)
                                    .issueDate(issueDate)
                                    .build();
                    validate(certificate);
                    certificates.add(certificate);
                } catch (IllegalArgumentException e) {
                    throw new CertificateImportException(
                            ErrorConstants.EXTERNAL_CSV_READ_FAILED + "invalid row " + line + ": "
                                    + e.getMessage(), List.of());
                }
            }
        } catch (IOException | CsvValidationException e) {
            throw new CertificateImportException(ErrorConstants.EXTERNAL_CSV_READ_FAILED + e.getMessage(), List.of());
        }

        return certificates;
    }


    protected static List<Certificate> parseRows(InputStream csvStream, Function<String[], List<Certificate>> rowParser) {
        List<Certificate> drafts = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        try (CSVReader csv = new CSVReader(new InputStreamReader(csvStream, StandardCharsets.UTF_8))) {
            String[] row;
            int line = 0;
            boolean firstRow = true;

            while ((row = csv.readNext()) != null) {
                line++;
                boolean skipRow = isBlankRow(row);
                if (!skipRow && firstRow) {
                    firstRow = false;
                    skipRow = isHeaderRow(row);
                }
                if (skipRow) {
                    continue;
                }

                try {
                    drafts.addAll(rowParser.apply(row));
                } catch (IllegalArgumentException e) {
                    errors.add(ErrorConstants.CSV_ROW_PREFIX + line + ": " + e.getMessage());
                }
            }
        } catch (IOException | CsvValidationException e) {
            throw new CertificateImportException(ErrorConstants.CSV_READ_FAILED + e.getMessage(), List.of());
        }

        if (!errors.isEmpty()) {
            throw new CertificateImportException(
                    String.format(ErrorConstants.CSV_INVALID_ROWS, errors.size()), errors);
        }
        if (drafts.isEmpty()) {
            throw new CertificateImportException(ErrorConstants.CSV_NO_CERTIFICATE_ROWS, List.of());
        }
        return drafts;
    }

    protected static String teamName(Certificate certificate) {
        return certificate instanceof TeamCertificate teamCertificate ? teamCertificate.getTeamName() : null;
    }

    /**
     * Applies the Jakarta Bean Validation constraints declared on
     * {@link Certificate} instead of hand-written name/email checks.
     */
    protected static void validate(Certificate certificate) {
        Set<ConstraintViolation<Certificate>> violations = VALIDATOR.validate(certificate);
        for (ConstraintViolation<Certificate> violation : violations) {
            String property = violation.getPropertyPath().toString();
            if (RECIPIENT_NAME_FIELD.equals(property)) {
                throw new IllegalArgumentException(ErrorConstants.CERTIFICATE_NAME_REQUIRED);
            }
            if (RECIPIENT_EMAIL_FIELD.equals(property)) {
                throw new IllegalArgumentException(
                        ErrorConstants.CERTIFICATE_EMAIL_INVALID + certificate.getRecipientEmail());
            }
        }
    }

    protected static List<String> splitSemicolon(String value) {
        List<String> parts = new ArrayList<>();
        if (value == null) {
            return parts;
        }
        for (String part : value.split(Constants.CSV_MULTI_VALUE_DELIMITER)) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                parts.add(trimmed);
            }
        }
        return parts;
    }

    protected static String cell(String[] row, int index) {
        return index < row.length && row[index] != null ? row[index].trim() : "";
    }

    protected static boolean isBlankRow(String[] row) {
        for (String cell : row) {
            if (cell != null && !cell.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    protected static boolean isHeaderRow(String[] row) {
        String first = row.length == 0 || row[0] == null ? "" : row[0].trim().toLowerCase(Locale.ROOT);
        String second = row.length < 2 || row[1] == null ? "" : row[1].trim().toLowerCase(Locale.ROOT);

        if (first.equals(Constants.CSV_HEADER_NAME) || first.equals(Constants.CSV_HEADER_TEAM_NAME)
                || first.equals(Constants.CSV_HEADER_MEMBER_NAME) || first.equals(Constants.CSV_HEADER_MEMBER_NAMES)) {
            return true;
        }
        return first.equals(Constants.CSV_HEADER_TEAM) && second.contains("member");
    }

    protected static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    protected static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
