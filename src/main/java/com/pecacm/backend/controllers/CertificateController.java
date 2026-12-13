package com.pecacm.backend.controllers;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.mapper.CertificateMapper;
import com.pecacm.backend.model.CertificateRequest;
import com.pecacm.backend.model.CertificateUpdateRequest;
import com.pecacm.backend.response.CertificateResponse;
import com.pecacm.backend.services.CertificateCsvService;
import com.pecacm.backend.services.CertificateService;
import com.pecacm.backend.services.MassMailService;
import com.pecacm.backend.services.TemplateGeneratorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/certificates")
@RequiredArgsConstructor
@PreAuthorize(Constants.HAS_ROLE_CORE_AND_ABOVE)
public class CertificateController {

    private final CertificateService certificateService;
    private final CertificateCsvService certificateCsvService;
    private final MassMailService massMailService;
    private final TemplateGeneratorService generatorService;
    private final CertificateMapper certificateMapper;

    @GetMapping
    public List<CertificateResponse> findByEventId(@RequestParam(required = true) Integer eventId) {
        return certificateService.findByEventId(eventId).stream()
                .map(certificateMapper::toResponse)
                .toList();
    }

    @GetMapping("/failed")
    public List<CertificateResponse> findFailedCertificates(@RequestParam(required = false) Optional<Integer> eventId) {
        return certificateService.findFailedCertificates(eventId).stream()
                .map(certificateMapper::toResponse)
                .toList();
    }

    @PostMapping("/retry/{eventId}")
    public ResponseEntity<String> retryFailedCertificates(@PathVariable Integer eventId) {
        massMailService.retryFailedForEvent(eventId);
        return ResponseEntity.ok(String.format(Constants.MASS_MAIL_RETRY_STARTED, eventId));
    }

    @GetMapping("/{id}")
    public CertificateResponse findCertificate(@PathVariable Long id) {
        return certificateMapper.toResponse(certificateService.findById(id));
    }

    @PostMapping
    public CertificateResponse save(@Valid @RequestBody CertificateRequest certificateRequest) {
        return certificateMapper.toResponse(certificateService.create(certificateRequest));
    }

    @PutMapping("/{id}")
    public CertificateResponse updateCertificate(@PathVariable Long id,
                                                 @Valid @RequestBody CertificateUpdateRequest certificateRequest) {
        return certificateMapper.toResponse(certificateService.updateCertificate(id, certificateRequest));
    }

    @DeleteMapping("/{id}")
    public void deleteCertificate(@PathVariable Long id) {
        certificateService.deleteCertificate(id);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadCertificate(@PathVariable Long id) {
        Certificate certificate = certificateService.findById(id);
        byte[] pdfBytes = generatorService.generateCertificatePdf(certificate);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + certificate.generateCertificateDownloadName() + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PostMapping("/mass-mail/{eventId}")
    public ResponseEntity<String> sendMassMail(@PathVariable Integer eventId) {
        int queued = massMailService.sendCertificatesForEvent(eventId);
        return ResponseEntity.ok(String.format(Constants.MASS_MAIL_STARTED, queued));
    }

    @PostMapping("/sync/{eventId}")
    public ResponseEntity<String> syncRegisteredParticipants(@PathVariable Integer eventId) {
        CertificateService.ParticipantSyncResult result =
                certificateService.createCertificatesForParticipants(eventId);
        return ResponseEntity.ok(String.format(
                Constants.CERTIFICATE_SYNC_SUCCESS, result.created().size(), result.participants()));
    }

    @PostMapping("/upload-csv/{eventId}")
    public ResponseEntity<String> uploadCsv(@PathVariable Integer eventId, @RequestParam("file") MultipartFile file) {
        CertificateCsvService.ImportResult result = certificateCsvService.importCertificates(eventId, file);

        String message = String.format(Constants.CERTIFICATE_IMPORT_SUCCESS, result.total());
        if (result.skipped() > 0) {
            message += String.format(Constants.CERTIFICATE_IMPORT_SKIPPED, result.skipped());
        }
        return ResponseEntity.ok(message);
    }
}
