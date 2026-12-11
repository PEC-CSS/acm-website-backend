package com.pecacm.backend.factory;

import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.enums.CertificateType;
import com.pecacm.backend.model.CertificateRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class CertificateFactoryTest {

    @Test
    void createsIndividualCertificateFromIndividualEvent() {
        CertificateRequest request = CertificateRequest.builder()
                .recipientName("Ada")
                .recipientEmail("ada@example.com")
                .build();

        IndividualCertificate certificate = assertInstanceOf(IndividualCertificate.class,
                CertificateFactory.createFor(request, IndividualEvent.builder().build(), false));

        assertEquals("Ada", certificate.getRecipientName());
        assertEquals("ada@example.com", certificate.getRecipientEmail());
        assertEquals(CertificateType.PARTICIPATION, certificate.getCertificateType());
    }

    @Test
    void createsTeamCertificateFromTeamEvent() {
        CertificateRequest request = CertificateRequest.builder()
                .recipientName("Ada")
                .recipientEmail("ada@example.com")
                .teamName("Byte Benders")
                .build();

        TeamCertificate certificate = assertInstanceOf(TeamCertificate.class,
                CertificateFactory.createFor(request, TeamEvent.builder().build(), true));

        assertEquals("Byte Benders", certificate.getTeamName());
    }
}
