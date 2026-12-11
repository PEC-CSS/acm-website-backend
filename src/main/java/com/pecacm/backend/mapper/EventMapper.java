package com.pecacm.backend.mapper;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.entities.Template;
import com.pecacm.backend.model.EventRequest;
import com.pecacm.backend.model.IndividualEventRequest;
import com.pecacm.backend.model.TeamEventRequest;
import com.pecacm.backend.response.EventResponse;
import com.pecacm.backend.response.IndividualEventResponse;
import com.pecacm.backend.response.TemplateResponse;
import com.pecacm.backend.response.TeamEventResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Optional;

@Mapper(componentModel = "spring", uses = TemplateMapper.class)
public interface EventMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "template", ignore = true)
    @Mapping(target = "mailingStartedAt", ignore = true)
    @Mapping(target = "relatedLink", defaultValue = "")
    IndividualEvent toIndividualEntity(IndividualEventRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "template", ignore = true)
    @Mapping(target = "mailingStartedAt", ignore = true)
    @Mapping(target = "relatedLink", defaultValue = "")
    TeamEvent toTeamEntity(TeamEventRequest request);

    default Event toEntity(EventRequest request) {
        if (request == null) {
            return null;
        }
        if (request instanceof TeamEventRequest teamEventRequest) {
            return toTeamEntity(teamEventRequest);
        }
        if (request instanceof IndividualEventRequest individualEventRequest) {
            return toIndividualEntity(individualEventRequest);
        }
        throw new IllegalArgumentException("Unsupported event request type: " + request.getClass().getName());
    }

    IndividualEventResponse toIndividualResponse(IndividualEvent event);

    TemplateResponse toTemplateResponse(Template template);

    default TemplateResponse map(Optional<Template> template) {
        return template == null ? null : template.map(this::toTemplateResponse).orElse(null);
    }

    TeamEventResponse toTeamResponse(TeamEvent event);

    default EventResponse toResponse(Event event) {
        if (event == null) {
            return null;
        }
        if (event instanceof TeamEvent teamEvent) {
            return toTeamResponse(teamEvent);
        }
        if (event instanceof IndividualEvent individualEvent) {
            return toIndividualResponse(individualEvent);
        }
        throw new IllegalArgumentException("Unsupported event type: " + event.getClass().getName());
    }
}
