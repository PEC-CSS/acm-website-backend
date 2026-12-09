package com.pecacm.backend.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CertificateTypeTest {

    @Test
    void blankValueDefaultsToParticipation() {
        assertEquals(CertificateType.PARTICIPATION, CertificateType.fromCsvValue(null));
        assertEquals(CertificateType.PARTICIPATION, CertificateType.fromCsvValue(""));
        assertEquals(CertificateType.PARTICIPATION, CertificateType.fromCsvValue("  "));
    }

    @Test
    void parsesEnumNamesCaseInsensitively() {
        assertEquals(CertificateType.PARTICIPATION, CertificateType.fromCsvValue("participation"));
        assertEquals(CertificateType.APPRECIATION, CertificateType.fromCsvValue("APPRECIATION"));
        assertEquals(CertificateType.SPECIAL_MENTION, CertificateType.fromCsvValue("special_mention"));
        assertEquals(CertificateType.WINNER_1ST, CertificateType.fromCsvValue("winner_1st"));
        assertEquals(CertificateType.WINNER_2ND, CertificateType.fromCsvValue("WINNER_2ND"));
        assertEquals(CertificateType.WINNER_3RD, CertificateType.fromCsvValue("winner-3rd"));
    }

    @Test
    void parsesFriendlyAliases() {
        assertEquals(CertificateType.WINNER_1ST, CertificateType.fromCsvValue("1st Place"));
        assertEquals(CertificateType.WINNER_2ND, CertificateType.fromCsvValue("second"));
        assertEquals(CertificateType.WINNER_3RD, CertificateType.fromCsvValue("3rd"));
        assertEquals(CertificateType.APPRECIATION, CertificateType.fromCsvValue("Certificate of Appreciation"));
        assertEquals(CertificateType.SPECIAL_MENTION, CertificateType.fromCsvValue("mention"));
    }

    @Test
    void rejectsUnknownType() {
        assertThrows(IllegalArgumentException.class, () -> CertificateType.fromCsvValue("gold-star"));
    }

    @Test
    void displayNamesAreHumanReadable() {
        assertEquals("1st Place", CertificateType.WINNER_1ST.getDisplayName());
        assertEquals("Certificate of Appreciation", CertificateType.APPRECIATION.getDisplayName());
    }
}
