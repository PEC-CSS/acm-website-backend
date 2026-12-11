package com.pecacm.backend.controllers;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualTemplate;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.Template;
import com.pecacm.backend.mapper.TemplateMapperImpl;
import com.pecacm.backend.repository.TemplateRepository;
import com.pecacm.backend.services.EventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.InputStream;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TemplateControllerTest {

    @Mock
    private TemplateRepository templateRepository;
    @Mock
    private EventService eventService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        TemplateController controller = new TemplateController(templateRepository, eventService,
                new TemplateMapperImpl());
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void getAllTemplatesReturnsMappedResponses() throws Exception {
        when(templateRepository.findAll()).thenReturn(List.of(
                IndividualTemplate.builder().id(1L).templateName("Ideathon Template").templatePdfPath("/t.pdf").build()));

        mockMvc.perform(get("/api/templates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].templateName").value("Ideathon Template"))
                .andExpect(jsonPath("$[0].templatePdfPath").value("/t.pdf"));
    }

    @Test
    void uploadTemplateDelegatesDatabaseStorageToEventService() throws Exception {
        byte[] pdf = "%PDF-test".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "template.pdf", "application/pdf", pdf);
        Template template = IndividualTemplate.builder()
                .id(2L)
                .templateName("template.pdf")
                .templatePdf(pdf)
                .build();
        Event event = IndividualEvent.builder()
                .id(1)
                .template(Optional.of(template))
                .build();
        when(eventService.attachTemplate(eq(1), any(InputStream.class), eq("template.pdf"))).thenReturn(event);

        mockMvc.perform(multipart("/api/templates/upload/1").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.templateName").value("template.pdf"));

        verify(eventService).attachTemplate(eq(1), any(InputStream.class), eq("template.pdf"));
    }
}
