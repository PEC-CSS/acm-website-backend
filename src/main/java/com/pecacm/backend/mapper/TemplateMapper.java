package com.pecacm.backend.mapper;

import com.pecacm.backend.entities.Template;
import com.pecacm.backend.response.TemplateResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface TemplateMapper {

    TemplateResponse toResponse(Template template);
}
