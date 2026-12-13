package com.pecacm.backend.controllers;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.exception.CertificateImportException;
import com.pecacm.backend.services.CertificateCsvService;
import com.pecacm.backend.services.CertificateService;
import com.pecacm.backend.services.EventService;
import com.pecacm.backend.services.MassMailService;
import com.pecacm.backend.services.TemplateGeneratorService;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.time.LocalDate;
import java.util.Optional;

@Controller
@RequestMapping("/ui")
@RequiredArgsConstructor
@Slf4j
@Profile("local")
@ConditionalOnProperty(name = "certificates.ui.enabled", havingValue = "true")
@Validated
public class CertificateUIController {

    private final EventService eventService;
    private final CertificateService certificateService;
    private final CertificateCsvService certificateCsvService;
    private final TemplateGeneratorService generatorService;
    private final MassMailService massMailService;

    @GetMapping
    public String showPortal(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = ErrorConstants.OFFSET_NOT_NEGATIVE) Optional<Integer> offset,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = ErrorConstants.PAGE_SIZE_POSITIVE) Optional<Integer> pageSize,
            @RequestParam(required = false) Integer eventId,
            @RequestParam(required = false) Optional<String> error,
            Model model) {
        Page<Event> page = eventService.findAll(offset, pageSize);
        model.addAttribute("events", page.getContent());
        model.addAttribute("page", page);
        model.addAttribute("selectedEventId", selectedEventId(page, eventId));
        if (error.isPresent()) {
            model.addAttribute("error", errorMessage(error.get()));
        }
        return "index";
    }

    private String errorMessage(String error) {
        return "generation-failed".equals(error)
                ? ErrorConstants.PDF_PROCESSING_FAILED
                : ErrorConstants.TEMPLATE_NOT_ASSIGNED;
    }

    private Integer selectedEventId(Page<Event> page, Integer requestedEventId) {
        if (requestedEventId != null) {
            return requestedEventId;
        }
        return page.hasContent() ? page.getContent().get(0).getId() : null;
    }


    private void addEventOptions(Model model, Integer eventId) {
        Page<Event> page = eventService.findAll(null, null);
        model.addAttribute("events", page.getContent());
        model.addAttribute("page", page);
        model.addAttribute("selectedEventId", selectedEventId(page, eventId));
    }

    @PostMapping("/upload")
    public String handleTemplateUpload(@RequestParam("eventId") Integer eventId,
                                     @RequestParam("file") MultipartFile file,
                                     Model model) {
        try {
            eventService.attachTemplate(eventId, file.getInputStream());
            return "redirect:/ui?success=true&eventId=" + eventId;
        } catch (Exception e) {
            log.error("Upload failed", e);
            model.addAttribute("error", "Upload failed: " + e.getMessage());
            addEventOptions(model, eventId);
            return "index";
        }
    }

    @PostMapping("/generate")
    public ResponseEntity<?> handleCertificateDownload(
            @RequestParam("eventId") Integer eventId,
            @RequestParam("recipientName") @NotBlank(message = ErrorConstants.CERTIFICATE_NAME_REQUIRED) String recipientName) {
        try {
            Event event = eventService.findById(eventId);

            if (event.getTemplate() == null) {
                return redirectToPortal(eventId, "no-template");
            }

            Certificate certificate = event instanceof TeamEvent
                    ? TeamCertificate.builder()
                            .recipientName(recipientName)
                            .recipientEmail("demo@example.com")
                            .event(event)
                            .issueDate(LocalDate.now().toString())
                            .build()
                    : IndividualCertificate.builder()
                            .recipientName(recipientName)
                            .recipientEmail("demo@example.com")
                            .event(event)
                            .issueDate(LocalDate.now().toString())
                            .build();

            byte[] pdfBytes = generatorService.generateCertificatePdf(certificate);
            ByteArrayResource resource = new ByteArrayResource(pdfBytes);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"certificate.pdf\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .contentLength(pdfBytes.length)
                    .body(resource);
        } catch (Exception e) {
            log.error("Generation failed", e);
            return redirectToPortal(eventId, "generation-failed");
        }
    }

    private ResponseEntity<Void> redirectToPortal(Integer eventId, String error) {
        return ResponseEntity.status(HttpStatus.SEE_OTHER)
                .location(URI.create("/ui?eventId=" + eventId + "&error=" + error))
                .build();
    }

    @PostMapping("/mass-mail")
    public String handleMassMail(@RequestParam("eventId") Integer eventId,
                                @RequestParam("file") MultipartFile file,
                                Model model) {
        try {
            CertificateCsvService.ImportResult result =
                    certificateCsvService.importCertificates(eventId, file);

            massMailService.sendCertificatesForEvent(eventId);
            return "redirect:/ui?count=" + result.total();
        } catch (CertificateImportException e) {
            log.warn("Mass mail CSV rejected: {}", e.getMessage());
            model.addAttribute("error", "Mass mail failed: " + e.getMessage());
            addEventOptions(model, eventId);
            return "index";
        } catch (Exception e) {
            log.error("Mass mail failed", e);
            model.addAttribute("error", "Mass mail failed: " + e.getMessage());
            addEventOptions(model, eventId);
            return "index";
        }
    }

    @PostMapping("/send-to-registered")
    public String handleSendToRegistered(@RequestParam("eventId") Integer eventId,
                                        Model model) {
        try {
            CertificateService.ParticipantSyncResult result =
                    certificateService.createCertificatesForParticipants(eventId);

            if (result.participants() == 0) {
                model.addAttribute("error", ErrorConstants.NO_PARTICIPANTS_FOR_EVENT);
                addEventOptions(model, eventId);
                return "index";
            }

            massMailService.sendCertificatesForEvent(eventId);
            return "redirect:/ui?count=" + result.created().size();
        } catch (Exception e) {
            log.error("Auto-sync failed", e);
            model.addAttribute("error", "Auto-sync failed: " + e.getMessage());
            addEventOptions(model, eventId);
            return "index";
        }
    }
}
