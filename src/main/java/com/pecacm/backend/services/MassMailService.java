package com.pecacm.backend.services;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Sends certificates through Gmail SMTP using an app password.
 *
 * <p>Configure {@code SMTP_EMAIL} (the Gmail address) and {@code SMTP_PASSWORD}
 * (a 16 character Gmail app password - not the account password). No Google
 * Cloud / OAuth client credentials are required.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MassMailService {

    private final TemplateGeneratorService generatorService;
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @jakarta.annotation.PostConstruct
    public void validateMailConfig() {
        warnIfMissing("spring.mail.username (SMTP_EMAIL)", fromEmail);
        warnIfMissing("spring.mail.password (SMTP_PASSWORD / Gmail app password)", mailPassword);
    }

    private void warnIfMissing(String property, String value) {
        if (isBlank(value)) {
            log.warn("{} is not configured. Mass mailing will fail.", property);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty() || value.contains("${");
    }

    @Async
    public void sendCertificates(Event event, List<Certificate> certificates) {
        log.info("Starting Gmail SMTP mass mail job for event: {}", event.getTitle());

        if (isBlank(fromEmail) || isBlank(mailPassword)) {
            log.error("Cannot send certificates: Gmail SMTP credentials are not configured. Set SMTP_EMAIL and SMTP_PASSWORD (app password).");
            return;
        }

        for (Certificate certificate : certificates) {
            try {
                byte[] pdfBytes = generatorService.generateCertificatePdf(certificate);
                MimeMessage mimeMessage = buildMimeMessage(certificate, event, pdfBytes);
                mailSender.send(mimeMessage);
                log.info("Sent certificate mail to: {}", certificate.getRecipientEmail());
            } catch (Exception e) {
                log.error("Failed to send certificate mail for: {}", certificate.getRecipientEmail(), e);
            }
        }
    }

    private MimeMessage buildMimeMessage(Certificate certificate, Event event, byte[] pdfBytes) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);

        helper.setFrom(fromEmail);
        helper.setTo(certificate.getRecipientEmail());
        helper.setSubject("Your Certificate for " + event.getTitle());
        helper.setText("Dear " + certificate.getRecipientName() + ",\n\n"
                + "Please find your certificate for " + event.getTitle() + " attached.\n\n"
                + "Best regards,\nACM Team");

        helper.addAttachment("Certificate_" + safeFileName(event.getTitle()) + ".pdf",
                new ByteArrayResource(pdfBytes), "application/pdf");
        return message;
    }

    private String safeFileName(String value) {
        return value == null ? "event" : value.replaceAll("[^a-zA-Z0-9-_]+", "_");
    }
}
