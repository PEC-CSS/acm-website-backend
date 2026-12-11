package com.pecacm.backend.controllers;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.IndividualTemplate;
import com.pecacm.backend.entities.Template;
import com.pecacm.backend.services.CertificateCsvService;
import com.pecacm.backend.services.CertificateService;
import com.pecacm.backend.services.EventService;
import com.pecacm.backend.services.MassMailService;
import com.pecacm.backend.services.TemplateGeneratorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class CertificateUIControllerTest {

    private MockMvc mockMvc;

    @Mock
    private EventService eventService;
    @Mock
    private CertificateService certificateService;
    @Mock
    private CertificateCsvService certificateCsvService;
    @Mock
    private TemplateGeneratorService generatorService;
    @Mock
    private MassMailService massMailService;

    @InjectMocks
    private CertificateUIController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void uploadRedirectsBackToTheUploadedEvent() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "template.pdf", "application/pdf", "pdf".getBytes());

        mockMvc.perform(multipart("/ui/upload").file(file).param("eventId", "2"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/ui?success=true&eventId=2"));

        verify(eventService).attachTemplate(anyInt(), any());
    }

    @Test
    void downloadRedirectsWhenEventHasNoTemplate() throws Exception {
        when(eventService.findById(2)).thenReturn(event(2, null));

        mockMvc.perform(post("/ui/generate")
                        .param("eventId", "2")
                        .param("recipientName", "Alice"))
                .andExpect(status().isSeeOther())
                .andExpect(redirectedUrl("/ui?eventId=2&error=no-template"));
    }

    @Test
    void downloadReturnsPdfWhenEventHasTemplate() throws Exception {
        byte[] pdf = "%PDF-1.4".getBytes();
        when(eventService.findById(2)).thenReturn(event(2, IndividualTemplate.builder()
                .templateName("Template")
                .templatePdfPath("uploads/template.pdf")
                .build()));
        when(generatorService.generateCertificatePdf(any(Certificate.class))).thenReturn(pdf);

        mockMvc.perform(post("/ui/generate")
                        .param("eventId", "2")
                        .param("recipientName", "Alice"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"certificate.pdf\""))
                .andExpect(content().contentType("application/pdf"))
                .andExpect(content().bytes(pdf));
    }

    private Event event(Integer id, Template template) {
        return IndividualEvent.builder()
                .id(id)
                .title("Demo Individual Certificate Event")
                .description("Demo event")
                .template( Optional.of(template) )
                .build();
    }
}
