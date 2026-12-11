package com.pecacm.backend.factory;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualTemplate;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.entities.TeamTemplate;
import com.pecacm.backend.entities.Template;

public final class TemplateFactory {

    private TemplateFactory() {
    }

    public static Template createFor(Event event) {
        return event instanceof TeamEvent ? new TeamTemplate() : new IndividualTemplate();
    }
}
