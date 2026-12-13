package com.pecacm.backend.mapper;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.model.EventRequest;
import com.pecacm.backend.model.IndividualEventRequest;
import com.pecacm.backend.model.TeamEventRequest;
import com.pecacm.backend.response.EventResponse;
import com.pecacm.backend.util.SecurityUtils;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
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

    default EventResponse toResponse(Event event) {
        return event == null ? null : EventResponse.from(event, SecurityUtils.isEbOrAbove());
    }
}
