package com.pecacm.backend.controllers;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.entities.TeamTemplate;
import com.pecacm.backend.entities.Template;
import com.pecacm.backend.mapper.EventMapperImpl;
import com.pecacm.backend.mapper.TemplateMapperImpl;
import com.pecacm.backend.services.EventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class EventsControllerTest {

    @Mock
    private EventService eventService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        EventMapperImpl eventMapper = new EventMapperImpl();
        ReflectionTestUtils.setField(eventMapper, "templateMapper", new TemplateMapperImpl());

        EventsController controller = new EventsController(eventService, eventMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void getSingleEventExposesPolymorphicTeamDetailsAndTemplate() throws Exception {
        Event event = TeamEvent.builder()
                .id(1)
                .title("Ideathon")
                .teamSize(3)
                .template(Optional.of( TeamTemplate.builder().id(2L).templateName("tmpl").build()   ))
                .build();
        when(eventService.findById(1)).thenReturn(event);

        mockMvc.perform(get("/events/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.eventType").value("TEAM"))
                .andExpect(jsonPath("$.teamSize").value(3))
                .andExpect(jsonPath("$.template.templateName").value("tmpl"));
    }

    @Test
    void createEventAcceptsRequestDtoAndReturnsResponse() throws Exception {
        when(eventService.save(any(Event.class))).thenAnswer(invocation -> {
            Event created = invocation.getArgument(0);
            created.setId(7);
            return created;
        });

        mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"INDIVIDUAL\",\"title\":\"Ideathon\",\"description\":\"A 24 hour hackathon\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.eventType").value("INDIVIDUAL"))
                .andExpect(jsonPath("$.title").value("Ideathon"));
    }

    @Test
    void createEventRejectsRequestWithoutTitle() throws Exception {
        mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"INDIVIDUAL\",\"description\":\"A 24 hour hackathon\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }
}
