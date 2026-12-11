package com.pecacm.backend.mapper;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.IndividualTemplate;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.entities.Template;
import com.pecacm.backend.model.IndividualEventRequest;
import com.pecacm.backend.model.TeamEventRequest;
import com.pecacm.backend.response.EventResponse;
import com.pecacm.backend.response.IndividualEventResponse;
import com.pecacm.backend.response.TeamEventResponse;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Optional;

class EventMapperTest {

    private final EventMapper mapper = eventMapperWithTemplateSupport();

    private EventMapper eventMapperWithTemplateSupport() {
        EventMapper eventMapper = Mappers.getMapper(EventMapper.class);
        ReflectionTestUtils.setField(eventMapper, "templateMapper", Mappers.getMapper(TemplateMapper.class));
        return eventMapper;
    }

    @Test
    void mapsIndividualRequestToIndividualEntity() {
        IndividualEventRequest request = IndividualEventRequest.builder()
                .title("Ideathon")
                .description("A 24 hour hackathon")
                .build();

        Event event = mapper.toEntity(request);

        assertInstanceOf(IndividualEvent.class, event);
        assertEquals("Ideathon", event.getTitle());
        assertEquals("A 24 hour hackathon", event.getDescription());
        assertNull(event.getId());
    }

    @Test
    void mapsTeamRequestToTeamEntityIncludingTeamSize() {
        TeamEventRequest request = TeamEventRequest.builder()
                .title("Ideathon")
                .description("A 24 hour hackathon")
                .teamSize(3)
                .build();

        Event event = mapper.toEntity(request);

        assertInstanceOf(TeamEvent.class, event);
        assertEquals(3, ((TeamEvent) event).getTeamSize().intValue());
    }

    @Test
    void defaultsRelatedLinkToEmptyStringWhenRequestOmitsIt() {
        IndividualEventRequest request = IndividualEventRequest.builder()
                .title("Ideathon")
                .description("A 24 hour hackathon")
                .build();

        Event event = mapper.toEntity(request);

        assertEquals("", event.getRelatedLink());
    }

    @Test
    void mapsIndividualEntityToIndividualResponseIncludingTemplate() {
        IndividualEvent event = IndividualEvent.builder()
                .id(1)
                .title("Ideathon")
                .description("A 24 hour hackathon")
                .template(Optional.of(IndividualTemplate.builder().id(9L).templateName("tmpl").templatePdfPath("/t.pdf").build()))
                .build();

        EventResponse response = mapper.toResponse(event);

        assertInstanceOf(IndividualEventResponse.class, response);
        assertEquals(1, response.getId().intValue());
        assertEquals("Ideathon", response.getTitle());
        assertEquals(9L, response.getTemplate().getId().longValue());
        assertEquals("tmpl", response.getTemplate().getTemplateName());
    }

    @Test
    void mapsTeamEntityToTeamResponseIncludingTeamSize() {
        TeamEvent event = TeamEvent.builder()
                .id(5)
                .title("Ideathon")
                .teamSize(4)
                .build();

        EventResponse response = mapper.toResponse(event);

        assertInstanceOf(TeamEventResponse.class, response);
        assertEquals(4, ((TeamEventResponse) response).getTeamSize().intValue());
    }

    @Test
    void mapsEntityWithoutTemplateToResponseWithNullTemplate() {
        IndividualEvent event = IndividualEvent.builder().id(2).title("Ideathon").build();

        EventResponse response = mapper.toResponse(event);

        assertNull(response.getTemplate());
    }
}
