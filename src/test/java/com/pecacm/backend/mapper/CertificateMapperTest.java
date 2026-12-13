package com.pecacm.backend.mapper;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.enums.CertificateSendStatus;
import com.pecacm.backend.enums.CertificateType;
import com.pecacm.backend.response.CertificateResponse;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CertificateMapperTest {

    private final CertificateMapper mapper = Mappers.getMapper(CertificateMapper.class);

    @Test
    void mapsEntityToResponseFlatteningEventAndTeamDetails() {
        Certificate certificate = TeamCertificate.builder()
                .id(11L)
                .recipientName("Ada")
                .recipientEmail("ada@example.com")
                .certificateType(CertificateType.WINNER_2ND)
                .sendStatus(CertificateSendStatus.SENT)
                .teamName("Byte Benders")
                .event(TeamEvent.builder().id(3).title("Ideathon").build())
                .build();

        CertificateResponse response = mapper.toResponse(certificate);

        assertEquals(11L, response.getId().longValue());
        assertEquals("ada@example.com", response.getRecipientEmail());
        assertEquals(3, response.getEventId().intValue());
        assertEquals("Ideathon", response.getEventTitle());
        assertEquals(CertificateType.WINNER_2ND, response.getCertificateType());
        assertEquals(CertificateSendStatus.SENT, response.getSendStatus());
        assertEquals("Byte Benders", response.getTeamName());
    }

    @Test
    void mapsIndividualCertificateWithoutEventOrTeamName() {
        Certificate certificate = IndividualCertificate.builder()
                .recipientEmail("ada@example.com")
                .build();

        CertificateResponse response = mapper.toResponse(certificate);

        assertNull(response.getEventId());
        assertNull(response.getEventTitle());
        assertNull(response.getTeamName());
    }
}
