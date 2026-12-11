package com.pecacm.backend.model;

import com.pecacm.backend.constants.ErrorConstants;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class TeamEventRequest extends EventRequest {

    @NotNull(message = ErrorConstants.EVENT_TEAM_SIZE_REQUIRED)
    @Positive(message = ErrorConstants.EVENT_TEAM_SIZE_POSITIVE)
    private Integer teamSize;
}
