package com.pecacm.backend.services;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.exception.CertificateImportException;
import com.pecacm.backend.exception.CertificateCsvUploadException;
import com.pecacm.backend.util.CertificateCsvParserFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CertificateCsvService {

    private final CertificateService certificateService;
    private final EventService eventService;
    private final MassMailLockService massMailLockService;

    public ImportResult importCertificates(Integer eventId, MultipartFile file) {
        try {
            Event event = eventService.findById(eventId);
            return importCertificates(event, file.getInputStream());
        } catch (IOException e) {
            throw new CertificateCsvUploadException(e);
        }
    }

    public ImportResult importCertificates(Event event, InputStream csvStream) {
        if (!massMailLockService.tryAcquire(event.getId())) {
            throw new AcmException(ErrorConstants.MASS_MAIL_IN_PROGRESS, HttpStatus.CONFLICT);
        }

        try {
            List<Certificate> drafts = CertificateCsvParserFactory.create(csvStream, event)
                    .parse();
            drafts.forEach(draft -> draft.setEvent(event));

            Map<String, Certificate> uniqueByEmail = new LinkedHashMap<>();
            LinkedHashSet<String> duplicateEmails = new LinkedHashSet<>();
            for (Certificate draft : drafts) {
                if (uniqueByEmail.putIfAbsent(normalize(draft.getRecipientEmail()), draft) != null) {
                    duplicateEmails.add(draft.getRecipientEmail());
                }
            }

            if (!duplicateEmails.isEmpty()) {
                throw new CertificateImportException(
                        ErrorConstants.CSV_DUPLICATE_EMAILS + String.join(", ", duplicateEmails), List.of());
            }

            List<Certificate> created = certificateService.replaceUnsentCertificates(
                    event.getId(), new ArrayList<>(uniqueByEmail.values()));
            return new ImportResult(created, drafts.size() - created.size());
        } finally {
            massMailLockService.release(event.getId());
        }
    }

    private static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public record ImportResult(List<Certificate> created, int skipped) {

        public int total() {
            return created.size();
        }
    }
}
