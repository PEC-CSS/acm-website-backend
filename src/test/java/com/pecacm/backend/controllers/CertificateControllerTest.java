package com.pecacm.backend.controllers;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.exception.CertificateCsvUploadException;
import com.pecacm.backend.exception.CertificateImportException;
import com.pecacm.backend.exception.ExceptionResponseHandler;
import com.pecacm.backend.mapper.CertificateMapperImpl;
import com.pecacm.backend.model.CertificateRequest;
import com.pecacm.backend.model.TeamCertificateUpdateRequest;
import com.pecacm.backend.services.CertificateCsvService;
import com.pecacm.backend.services.CertificateService;
import com.pecacm.backend.services.MassMailService;
import com.pecacm.backend.services.TemplateGeneratorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CertificateControllerTest {

    @Mock
    private CertificateService certificateService;
    @Mock
    private CertificateCsvService certificateCsvService;
    @Mock
    private MassMailService massMailService;
    @Mock
    private TemplateGeneratorService generatorService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        CertificateController controller = new CertificateController(
                certificateService, certificateCsvService, massMailService, generatorService,
                new CertificateMapperImpl());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ExceptionResponseHandler())
                .build();
    }

    @Test
    void findByEventIdReturnsMappedCertificateResponses() throws Exception {
        Event event = IndividualEvent.builder().id(1).title("Ideathon").build();
        when(certificateService.findByEventId(1)).thenReturn(List.of(
                IndividualCertificate.builder().id(2L).recipientName("Ada").recipientEmail("ada@x.com").event(event).build()));

        mockMvc.perform(get("/api/certificates").param("eventId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].recipientEmail").value("ada@x.com"))
                .andExpect(jsonPath("$[0].eventId").value(1))
                .andExpect(jsonPath("$[0].eventTitle").value("Ideathon"));
    }

    @Test
    void saveMapsRequestAndReturnsResponse() throws Exception {
        when(certificateService.create(any(CertificateRequest.class))).thenAnswer(invocation -> {
            return IndividualCertificate.builder()
                    .id(99L)
                    .recipientName("Ada")
                    .recipientEmail("ada@x.com")
                    .build();
        });

        mockMvc.perform(post("/api/certificates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientName\":\"Ada\",\"recipientEmail\":\"ada@x.com\",\"eventId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(99))
                .andExpect(jsonPath("$.recipientName").value("Ada"));
    }

    @Test
    void updateMapsTeamRequestFromDiscriminator() throws Exception {
        when(certificateService.updateCertificate(eq(12L), any(TeamCertificateUpdateRequest.class))).thenReturn(
                TeamCertificate.builder()
                        .id(12L)
                        .recipientName("Ada")
                        .recipientEmail("ada@x.com")
                        .teamName("Byte Benders")
                        .build());

        mockMvc.perform(put("/api/certificates/12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"certificateKind\":\"TEAM\",\"recipientName\":\"Ada\","
                                + "\"recipientEmail\":\"ada@x.com\",\"eventId\":1,\"teamName\":\"Byte Benders\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teamName").value("Byte Benders"));

        verify(certificateService).updateCertificate(eq(12L), any(TeamCertificateUpdateRequest.class));
    }

    @Test
    void saveRejectsRequestWithoutRecipientName() throws Exception {
        mockMvc.perform(post("/api/certificates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientEmail\":\"ada@x.com\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(certificateService);
    }

    @Test
    void uploadCsvReturnsBadRequestErrorResponseForImportFailures() throws Exception {
        when(certificateCsvService.importCertificates(eq(1), any(MultipartFile.class)))
                .thenThrow(new CertificateImportException("CSV is invalid", List.of()));

        mockMvc.perform(multipart("/api/certificates/upload-csv/1")
                        .file(new MockMultipartFile("file", "certificates.csv", "text/csv", "data".getBytes())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("CSV is invalid"));
    }

    @Test
    void uploadCsvReturnsInternalServerErrorWhenFileCannotBeRead() throws Exception {
        when(certificateCsvService.importCertificates(eq(1), any(MultipartFile.class)))
                .thenThrow(new CertificateCsvUploadException(new IOException("disk failure")));

        mockMvc.perform(multipart("/api/certificates/upload-csv/1")
                        .file(new MockMultipartFile("file", "certificates.csv", "text/csv", new byte[0])))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("Error processing CSV upload"));
    }
}
