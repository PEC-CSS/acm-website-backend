package com.pecacm.backend.mapper;

import com.pecacm.backend.entities.Template;
    import com.pecacm.backend.entities.IndividualTemplate;
import com.pecacm.backend.response.TemplateResponse;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TemplateMapperTest {

    private final TemplateMapper mapper = Mappers.getMapper(TemplateMapper.class);

    @Test
    void mapsTemplateToResponse() {
        Template template = IndividualTemplate.builder()
                .id(5L)
                .templateName("Ideathon Template")
                .templatePdfPath("/uploads/template.pdf")
                .build();

        TemplateResponse response = mapper.toResponse(template);

        assertEquals(5L, response.getId().longValue());
        assertEquals("Ideathon Template", response.getTemplateName());
        assertEquals("/uploads/template.pdf", response.getTemplatePdfPath());
    }
}
