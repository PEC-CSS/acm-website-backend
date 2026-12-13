package com.pecacm.backend.controllers;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.entities.TeamTemplate;
import com.pecacm.backend.mapper.EventMapper;
import com.pecacm.backend.response.IndividualEventResponse;
import com.pecacm.backend.response.EventResponse;
import com.pecacm.backend.services.EventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class EventsControllerTest {

    @Mock
    private EventService eventService;
    @Mock
    private EventMapper eventMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        EventsController controller = new EventsController(eventService, eventMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void getSingleEventExposesTeamDetailsAndTemplate() throws Exception {
        Event event = TeamEvent.builder()
                .id(1)
                .title("Ideathon")
                .teamSize(3)
                .template(TeamTemplate.builder().id(2L).templateName("tmpl").build())
                .build();
        when(eventService.getEventResponse(1)).thenReturn(EventResponse.from(event, false));

        mockMvc.perform(get("/events/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.eventType").value("TEAM"))
                .andExpect(jsonPath("$.teamSize").value(3))
                .andExpect(jsonPath("$.template.templateName").value("tmpl"));
    }

    @Test
    void createEventAcceptsIndividualRequest() throws Exception {
        IndividualEventResponse response = new IndividualEventResponse();
        response.setId(7);
        response.setTitle("Ideathon");
        when(eventService.createEvent(any())).thenReturn(response);

        mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"INDIVIDUAL\",\"title\":\"Ideathon\",\"description\":\"A 24 hour hackathon\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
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
