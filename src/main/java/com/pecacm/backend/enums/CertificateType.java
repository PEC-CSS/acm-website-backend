package com.pecacm.backend.enums;

import java.util.Locale;

/**
 * Types of certificates the portal can issue. The display name is what gets
 * written into the {@code certificate_type} form field of the PDF template.
 */
public enum CertificateType {
    PARTICIPATION("Certificate of Participation"),
    APPRECIATION("Certificate of Appreciation"),
    SPECIAL_MENTION("Certificate of Special Mention"),
    WINNER_1ST("1st Place"),
    WINNER_2ND("2nd Place"),
    WINNER_3RD("3rd Place");

    private final String displayName;

    CertificateType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Parses a CSV value. Blank values default to {@link #PARTICIPATION}; enum
     * names and a few friendly aliases (e.g. "1st Place") are accepted.
     */
    public static CertificateType fromCsvValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return PARTICIPATION;
        }

        String normalized = value.trim().toLowerCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');

        switch (normalized) {
            case "participation":
            case "participant":
            case "certificate_of_participation":
                return PARTICIPATION;
            case "appreciation":
            case "certificate_of_appreciation":
                return APPRECIATION;
            case "special_mention":
            case "mention":
            case "certificate_of_special_mention":
                return SPECIAL_MENTION;
            case "winner_1st":
            case "winner1":
            case "1st":
            case "1st_place":
            case "first":
            case "first_place":
                return WINNER_1ST;
            case "winner_2nd":
            case "winner2":
            case "2nd":
            case "2nd_place":
            case "second":
            case "second_place":
                return WINNER_2ND;
            case "winner_3rd":
            case "winner3":
            case "3rd":
            case "3rd_place":
            case "third":
            case "third_place":
                return WINNER_3RD;
            default:
                throw new IllegalArgumentException("Unknown certificate type '" + value
                        + "'. Expected one of: PARTICIPATION, APPRECIATION, SPECIAL_MENTION, WINNER_1ST, WINNER_2ND, WINNER_3RD.");
        }
    }
}
