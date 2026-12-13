package com.pecacm.backend.services;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Template;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.repository.EventRepository;
import com.pecacm.backend.repository.TemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private final TemplateRepository templateRepository;
    private final EventRepository eventRepository;

    public List<Template> findAll() {
        return templateRepository.findAll();
    }

    public void delete(Long id) {
        if (!templateRepository.existsById(id)) {
            throw new AcmException(ErrorConstants.TEMPLATE_NOT_FOUND + id, HttpStatus.NOT_FOUND);
        }
        if (eventRepository.existsByTemplateId(id)) {
            throw new AcmException(ErrorConstants.TEMPLATE_IN_USE, HttpStatus.CONFLICT);
        }
        templateRepository.deleteById(id);
    }
}
