package com.pecacm.backend.controllers;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.exception.CertificateImportException;
import com.pecacm.backend.repository.EventRepository;
import com.pecacm.backend.services.CertificateCsvService;
import com.pecacm.backend.services.CertificateService;
import com.pecacm.backend.services.MassMailService;
import com.pecacm.backend.services.TemplateGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/certificates")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize(Constants.HAS_ROLE_CORE_AND_ABOVE)
public class CertificateController {

    private final CertificateService certificateService;
    private final CertificateCsvService certificateCsvService;
    private final MassMailService massMailService;
    private final TemplateGeneratorService generatorService;
    private final EventRepository eventRepository;

    @GetMapping
    public List<Certificate> getAllCertificates(@RequestParam(required = false) Integer eventId) {
        if (eventId != null) {
            return certificateService.getCertificatesByEventId(eventId);
        }
        return certificateService.getAllCertificates();
    }

    @GetMapping("/{id}")
    public Certificate getCertificate(@PathVariable Long id) {
        return certificateService.getCertificateById(id);
    }

    @PostMapping
    public Certificate createCertificate(@RequestBody Certificate certificate) {
        return certificateService.createCertificate(certificate);
    }

    @PutMapping("/{id}")
    public Certificate updateCertificate(@PathVariable Long id, @RequestBody Certificate certificate) {
        return certificateService.updateCertificate(id, certificate);
    }

    @DeleteMapping("/{id}")
    public void deleteCertificate(@PathVariable Long id) {
        certificateService.deleteCertificate(id);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadCertificate(@PathVariable Long id) {
        Certificate certificate = certificateService.getCertificateById(id);
        byte[] pdfBytes = generatorService.generateCertificatePdf(certificate);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"certificate.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PostMapping("/mass-mail/{eventId}")
    public ResponseEntity<String> sendMassMail(@PathVariable Integer eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + eventId));
        
        List<Certificate> certificates = certificateService.getCertificatesByEventId(eventId);

        if (certificates.isEmpty()) {
            return ResponseEntity.badRequest().body("No certificates found for this event.");
        }

        massMailService.sendCertificates(event, certificates);
        return ResponseEntity.ok("Mass mail job started for " + certificates.size() + " recipients.");
    }

    @PostMapping("/upload-csv/{eventId}")
    public ResponseEntity<String> uploadCsv(@PathVariable Integer eventId, @RequestParam("file") MultipartFile file) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + eventId));

        try {
            CertificateCsvService.ImportResult result =
                    certificateCsvService.importCertificates(event, file.getInputStream());

            String message = "Successfully imported " + result.created().size() + " certificate(s).";
            if (result.skipped() > 0) {
                message += " Skipped " + result.skipped() + " duplicate(s).";
            }
            return ResponseEntity.ok(message);
        } catch (CertificateImportException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (IOException e) {
            log.error("CSV processing error", e);
            return ResponseEntity.internalServerError().body("Error processing CSV: " + e.getMessage());
        }
    }
}
