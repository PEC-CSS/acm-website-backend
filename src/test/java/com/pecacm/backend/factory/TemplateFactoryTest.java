package com.pecacm.backend.factory;

import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.IndividualTemplate;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.entities.TeamTemplate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class TemplateFactoryTest {

    @Test
    void createsTemplateForEventType() {
        assertInstanceOf(IndividualTemplate.class,
                TemplateFactory.createFor(IndividualEvent.builder().build()));
        assertInstanceOf(TeamTemplate.class,
                TemplateFactory.createFor(TeamEvent.builder().build()));
    }
}
