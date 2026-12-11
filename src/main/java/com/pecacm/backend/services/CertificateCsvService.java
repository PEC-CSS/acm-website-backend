package com.pecacm.backend.services;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.exception.CertificateCsvUploadException;
import com.pecacm.backend.repository.UserRepository;
import com.pecacm.backend.util.CertificateCsvParserFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CertificateCsvService {

    private final CertificateService certificateService;
    private final EventService eventService;
    private final MassMailLockService massMailLockService;
    private final UserRepository userRepository;
    private final ExternalCertificateStore externalCertificateStore;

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
            for (Certificate draft : drafts) {
                uniqueByEmail.putIfAbsent(normalize(draft.getRecipientEmail()), draft);
            }

            Set<String> registeredEmails = registeredEmails(uniqueByEmail.values().stream().toList());
            List<Certificate> registered = new ArrayList<>();
            List<Certificate> external = new ArrayList<>();
            for (Certificate draft : uniqueByEmail.values()) {
                if (registeredEmails.contains(normalize(draft.getRecipientEmail()))) {
                    registered.add(draft);
                } else {
                    external.add(draft);
                }
            }

            List<Certificate> created = certificateService.replaceUnsentCertificates(event.getId(), registered);
            if (external.isEmpty()) {
                externalCertificateStore.delete(event.getId());
            } else {
                externalCertificateStore.save(event.getId(), external);
            }

            int skipped = drafts.size() - created.size() - external.size();
            return new ImportResult(created, external.size(), skipped);
        } finally {
            massMailLockService.release(event.getId());
        }
    }

    private Set<String> registeredEmails(List<Certificate> drafts) {
        List<String> emails = drafts.stream()
                .map(Certificate::getRecipientEmail)
                .toList();
        if (emails.isEmpty()) {
            return Set.of();
        }

        return userRepository.findAllByEmail(emails).stream()
                .map(User::getEmail)
                .map(CertificateCsvService::normalize)
                .collect(Collectors.toSet());
    }

    private static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public record ImportResult(List<Certificate> created, int external, int skipped) {

        public int total() {
            return created.size() + external;
        }
    }
}
