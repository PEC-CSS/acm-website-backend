package com.pecacm.backend.controllers;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.Template;
import com.pecacm.backend.mapper.TemplateMapper;
import com.pecacm.backend.repository.TemplateRepository;
import com.pecacm.backend.response.TemplateResponse;
import com.pecacm.backend.services.EventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/templates")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize(Constants.HAS_ROLE_CORE_AND_ABOVE)
public class TemplateController {

    private final TemplateRepository templateRepository;
    private final EventService eventService;
    private final TemplateMapper templateMapper;

    @GetMapping
    public List<TemplateResponse> getAllTemplates() {
        return templateRepository.findAll().stream()
                .map(templateMapper::toResponse)
                .toList();
    }

    @PostMapping("/upload/{eventId}")
    public ResponseEntity<TemplateResponse> uploadTemplate(@PathVariable Integer eventId, @RequestParam("file") MultipartFile file) {
        try {
            Event event = eventService.attachTemplate(eventId, file.getInputStream(), file.getOriginalFilename());
            Template template = event.getTemplate().orElseThrow();
            return ResponseEntity.ok(templateMapper.toResponse(template));
        } catch (IOException e) {
            log.error("Failed to upload template", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTemplate(@PathVariable Long id) {
        templateRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
