package com.pecacm.backend.enums;

import java.util.Arrays;
import java.util.stream.Collectors;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum CertificateType {
    PARTICIPATION("Certificate of Participation"),
    APPRECIATION("Certificate of Appreciation"),
    SPECIAL_MENTION("Certificate of Special Mention"),
    WINNER_1ST("1st Place"),
    WINNER_2ND("2nd Place"),
    WINNER_3RD("3rd Place");

    private final String displayName;

    public static CertificateType fromCsvValue(String value) {
        if (value == null || value.isBlank()) {
            return PARTICIPATION;
        }

        String canonical = value.trim();
        for (CertificateType type : values()) {
            if (type.name().equalsIgnoreCase(canonical)) {
                return type;
            }
        }

        throw new IllegalArgumentException("Unknown certificate type '" + value
                + "'. Expected one of: " + expectedCsvValues() + ".");
    }

    private static String expectedCsvValues() {
        return Arrays.stream(values())
                .map(Enum::name)
                .collect(Collectors.joining(", "));
    }
}
