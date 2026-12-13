package com.pecacm.backend.services;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.enums.CertificateSendStatus;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Async worker that actually sends certificate emails. Controllers should go
 * through {@link MassMailService}, which owns the use-case orchestration.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MassMailWorker {

    private static final int LOCK_REFRESH_EVERY = 25;

    private final TemplateGeneratorService generatorService;
    private final JavaMailSender mailSender;
    private final CertificateService certificateService;
    private final MassMailLockService lockService;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${certificates.mail.base-timeout-seconds:" + Constants.MASS_MAIL_BASE_TIMEOUT_SECONDS + "}")
    private long baseTimeoutSeconds = Constants.MASS_MAIL_BASE_TIMEOUT_SECONDS;

    @Value("${certificates.mail.per-certificate-seconds:" + Constants.MASS_MAIL_PER_CERTIFICATE_SECONDS + "}")
    private long perCertificateSeconds = Constants.MASS_MAIL_PER_CERTIFICATE_SECONDS;

    @Value("${certificates.mail.max-timeout-seconds:" + Constants.MASS_MAIL_MAX_TIMEOUT_SECONDS + "}")
    private long maxTimeoutSeconds = Constants.MASS_MAIL_MAX_TIMEOUT_SECONDS;

    private Clock clock = Clock.systemDefaultZone();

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
        try {
            processCertificates(event, certificates);
        } finally {
            lockService.release(event.getId());
        }
    }

    @Async
    public void retryFailed(Event event) {
        try {
            int reset = certificateService.resetFailedForRetry(event.getId());
            log.info("Reset {} failed certificate(s) for retry on event: {}", reset, event.getTitle());
            processCertificates(event, certificateService.findByEventId(event.getId()));
        } finally {
            lockService.release(event.getId());
        }
    }

    private void processCertificates(Event event, List<Certificate> certificates) {
        if (isBlank(fromEmail) || isBlank(mailPassword)) {
            log.error(ErrorConstants.MAIL_CREDENTIALS_MISSING);
            return;
        }

        Duration timeLimit = timeLimitFor(certificates.size());
        LocalDateTime deadline = LocalDateTime.now(clock).plus(timeLimit);
        log.info("Starting Gmail SMTP mass mail job for event: {} ({} certificate(s), time limit {})",
                event.getTitle(), certificates.size(), timeLimit);

        int sent = 0;
        int failed = 0;
        int skipped = 0;
        int notAttempted = 0;
        int attempted = 0;

        for (int i = 0; i < certificates.size(); i++) {
            Certificate certificate = certificates.get(i);

            // Re-check the persisted state: the passed-in list may be stale if
            // a previous job was taken over after a crash.
            if (certificate.getSendStatus() == CertificateSendStatus.SENT
                    || (certificate.getId() != null && certificateService.isSent(certificate.getId()))) {
                skipped++;
                log.info("Skipping certificate for {} - already sent.", certificate.getRecipientEmail());
                continue;
            }

            // Stop before starting another send once the job budget is used up.
            // The rest stay PENDING, so a later run picks them up again.
            if (LocalDateTime.now(clock).isAfter(deadline)) {
                notAttempted = countUnsent(certificates, i);
                log.warn("Mass mail time limit of {} reached for event '{}': {} certificate(s) were not attempted "
                        + "and remain queued for a later run", timeLimit, event.getTitle(), notAttempted);
                break;
            }

            refreshLockIfNeeded(event, attempted++);

            try {
                send(certificate, event);
            } catch (Exception e) {
                failed++;
                recordFailure(certificate, e);
                log.error("Failed to send certificate mail for: {}", certificate.getRecipientEmail(), e);
                continue;
            }

            // The mail is out; only persist the success state. If this fails we
            // keep the certificate retryable rather than marking it failed.
            try {
                certificateService.markAsSent(certificate.getId());
                sent++;
            } catch (Exception e) {
                log.error("Certificate was emailed to {} but SENT status could not be saved; it may be retried.",
                        certificate.getRecipientEmail(), e);
            }
        }

        log.info("Mass mail job finished for event: {}. Sent: {}, failed: {}, skipped (already sent): {}, "
                        + "not attempted (time limit): {}",
                event.getTitle(), sent, failed, skipped, notAttempted);
    }

    private void send(Certificate certificate, Event event) throws MessagingException {
        byte[] pdfBytes = generatorService.generateCertificatePdf(certificate);
        MimeMessage mimeMessage = buildMimeMessage(certificate, event, pdfBytes);
        mailSender.send(mimeMessage);
    }

    private void refreshLockIfNeeded(Event event, int attempted) {
        // Keep the event lock alive during long jobs so it is not mistaken for
        // a stale lock and taken over.
        if (attempted > 0 && attempted % LOCK_REFRESH_EVERY == 0) {
            lockService.refresh(event.getId());
        }
    }

    /**
     * Time budget for a batch: a fixed base plus a per-certificate allowance,
     * capped so an unusually large list cannot hold the job (and its lock) for
     * an unbounded amount of time.
     */
    Duration timeLimitFor(int certificateCount) {
        long seconds = baseTimeoutSeconds + perCertificateSeconds * Math.max(certificateCount, 0);
        if (maxTimeoutSeconds > 0) {
            seconds = Math.min(seconds, maxTimeoutSeconds);
        }
        return Duration.ofSeconds(Math.max(seconds, 1));
    }

    private int countUnsent(List<Certificate> certificates, int fromIndex) {
        int count = 0;
        for (int i = fromIndex; i < certificates.size(); i++) {
            if (certificates.get(i).getSendStatus() != CertificateSendStatus.SENT) {
                count++;
            }
        }
        return count;
    }

    private void recordFailure(Certificate certificate, Exception cause) {
        try {
            certificateService.markAsFailed(certificate.getId(), cause.getMessage());
        } catch (Exception persistenceError) {
            log.error("Could not persist FAILED status for {}", certificate.getRecipientEmail(), persistenceError);
        }
    }

    private MimeMessage buildMimeMessage(Certificate certificate, Event event, byte[] pdfBytes) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);

        helper.setFrom(fromEmail);
        helper.setTo(certificate.getRecipientEmail());
        helper.setSubject(Constants.CERTIFICATE_EMAIL_SUBJECT + event.getTitle());
        helper.setText(String.format(Constants.CERTIFICATE_EMAIL_BODY,
                certificate.getRecipientName(), event.getTitle()));

        helper.addAttachment(Constants.CERTIFICATE_ATTACHMENT_PREFIX + safeFileName(event.getTitle()) + ".pdf",
                new ByteArrayResource(pdfBytes), "application/pdf");
        return message;
    }

    private String safeFileName(String value) {
        return value == null
                ? Constants.CERTIFICATE_DEFAULT_ATTACHMENT_NAME
                : value.replaceAll("[^a-zA-Z0-9-_]+", "_");
    }
}
