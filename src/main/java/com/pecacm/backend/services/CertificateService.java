package com.pecacm.backend.services;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.entities.Transaction;
import com.pecacm.backend.enums.CertificateSendStatus;
import com.pecacm.backend.enums.EventRole;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.factory.CertificateFactory;
import com.pecacm.backend.model.CertificateRequest;
import com.pecacm.backend.model.CertificateUpdateRequest;
import com.pecacm.backend.model.TeamCertificateUpdateRequest;
import com.pecacm.backend.repository.CertificateRepository;
import com.pecacm.backend.repository.TransactionRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CertificateService {

    private final CertificateRepository certificateRepository;
    private final EventService eventService;
    private final TransactionRepository transactionRepository;
    private final Validator validator;
    private final Clock clock;


    public List<Certificate> findAllCertificates() {
        return certificateRepository.findAll();
    }

    public List<Certificate> findByEventId(Integer eventId) {
        return certificateRepository.findByEventId(eventId);
    }

    public boolean existsByEmailAndEvent(String email, Integer eventId) {
        return certificateRepository.existsByRecipientEmailAndEventId(email, eventId);
    }

    public Certificate findById(Long id) {
        return certificateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Certificate not found with id: " + id));
    }


    public Certificate create(CertificateRequest request) {
        String email = request.getRecipientEmail();
        try{
            if (existsByEmailAndEvent(request.getRecipientEmail(), request.getEventId()))
                throw duplicateCertificate(request.getRecipientEmail());

            var eventReference =eventService.findCertificateEventReference(request.getEventId());
            Certificate certificate = CertificateFactory.createFor(
                    request, eventReference.event(), eventReference.teamEvent());
            validate(certificate);
            log.info("Creating new certificate for {}", certificate.getRecipientName());
            return certificateRepository.save(certificate);
        }
        catch (DataIntegrityViolationException e) {
            throw duplicateCertificate(email);
        }
    }


    private AcmException duplicateCertificate(String email) {
        return new AcmException(
            String.format(ErrorConstants.CERTIFICATE_ALREADY_EXISTS, email),
                HttpStatus.CONFLICT);
    }

    private void validate(Certificate certificate) {
        Set<ConstraintViolation<Certificate>> violations = validator.validate(certificate);
        if (violations.isEmpty()) {
            return;
        }

        String message = violations.stream()
                .sorted(Comparator.comparing(violation -> violation.getPropertyPath().toString()))
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining("; "));
        throw new AcmException(message, HttpStatus.BAD_REQUEST);
    }

    public Certificate updateCertificate(Long id, CertificateUpdateRequest request) {
        Certificate certificate = findById(id);
        Event event = eventService.findById(request.getEventId());
        boolean teamRequest = request instanceof TeamCertificateUpdateRequest;
        if ((certificate instanceof TeamCertificate) != teamRequest
                || (event instanceof TeamEvent) != teamRequest) {
            throw new AcmException("Certificate request type must match the certificate and event type",
                    HttpStatus.BAD_REQUEST);
        }

        if (request.getRecipientName() != null) {
            certificate.setRecipientName(request.getRecipientName());
        }
        if (request.getRecipientEmail() != null) {
            certificate.setRecipientEmail(request.getRecipientEmail());
        }
        if (request.getCertificateUrl() != null) {
            certificate.setCertificateUrl(request.getCertificateUrl());
        }
        certificate.setEvent(event);
        if (request.getIssueDate() != null) {
            certificate.setIssueDate(request.getIssueDate());
        }
        if (request.getCertificateType() != null) {
            certificate.setCertificateType(request.getCertificateType());
        }
        if (request.getPhotoUrl() != null) {
            certificate.setPhotoUrl(request.getPhotoUrl());
        }
        if (request instanceof TeamCertificateUpdateRequest teamRequestDetails
                && teamRequestDetails.getTeamName() != null) {
            ((TeamCertificate) certificate).setTeamName(teamRequestDetails.getTeamName());
        }
        validate(certificate);

        try {
            return certificateRepository.save(certificate);
        } catch (DataIntegrityViolationException e) {
            throw duplicateCertificate(certificate.getRecipientEmail());
        }
    }


    public boolean isSent(Long certificateId) {
        return certificateRepository.existsByIdAndSendStatus(certificateId, CertificateSendStatus.SENT);
    }

    public List<Certificate> findFailedCertificates(Optional<Integer> eventId) {
        return eventId.map(id -> certificateRepository.findBySendStatusAndEventId(CertificateSendStatus.FAILED, id))
                .orElseGet(() -> certificateRepository.findBySendStatus(CertificateSendStatus.FAILED));
    }

    /**
     * Replaces every unsent certificate of an event with the supplied drafts.
     * Already-sent certificates are never touched, so a re-uploaded CSV can only
     * affect recipients that have not received their certificate yet.
     *
     * @return the persisted certificates, reset to {@link CertificateSendStatus#PENDING}
     */
    @Transactional
    public List<Certificate> replaceUnsentCertificates(Integer eventId, List<Certificate> certificates) {
        long removed = certificateRepository.deleteByEventIdAndSendStatusIn(eventId,
                List.of(CertificateSendStatus.PENDING, CertificateSendStatus.FAILED));

        List<Certificate> saved = new ArrayList<>();
        for (Certificate certificate : certificates) {
            // A recipient that already received their certificate must not get
            // a second row (and a second email) from a re-uploaded CSV.
            if (certificateRepository.existsByRecipientEmailAndEventIdAndSendStatus(
                    certificate.getRecipientEmail(), eventId, CertificateSendStatus.SENT)) {
                continue;
            }

            certificate.setSendStatus(CertificateSendStatus.PENDING);
            certificate.setSendError(null);
            certificate.setLastAttemptAt(null);
            saved.add(certificateRepository.save(certificate));
        }

        log.info("Replaced {} unsent certificate(s) for event {} with {} new certificate(s)",
                removed, eventId, saved.size());
        return saved;
    }

    /**
     * Creates certificates for every registered participant of the event that
     * does not have one yet. Participants without a certificate are the only
     * ones counted as new; already-issued rows are left untouched.
     */
    @Transactional
    public ParticipantSyncResult createCertificatesForParticipants(Integer eventId) {
        Event event = eventService.findById(eventId);
        List<Transaction> transactions = transactionRepository.findListByEventIdAndRoles(
                eventId, List.of(EventRole.PARTICIPANT));

        List<Certificate> created = new ArrayList<>();
        for (Transaction transaction : transactions) {
            String email = transaction.getUser().getEmail();
            if (existsByEmailAndEvent(email, eventId)) {
                continue;
            }

            Certificate certificate;
            if (event instanceof TeamEvent) {
                certificate = TeamCertificate.builder()
                        .recipientName(transaction.getUser().getName())
                        .recipientEmail(email)
                        .event(event)
                        .issueDate(LocalDate.now(clock).toString())
                        .build();
            } else {
                certificate = IndividualCertificate.builder()
                        .recipientName(transaction.getUser().getName())
                        .recipientEmail(email)
                        .event(event)
                        .issueDate(LocalDate.now(clock).toString())
                        .build();
            }
            created.add(certificateRepository.save(certificate));
        }

        return new ParticipantSyncResult(transactions.size(), created);
    }

    public record ParticipantSyncResult(int participants, List<Certificate> created) {
    }

    @Transactional
    public int resetFailedForRetry(Integer eventId) {
        return certificateRepository.updateSendStatusForEvent(
                eventId, CertificateSendStatus.FAILED, CertificateSendStatus.PENDING);
    }

    @Transactional
    public void markAsSent(Long certificateId) {
        certificateRepository.updateSendStatusById(
                certificateId, CertificateSendStatus.SENT, null, LocalDateTime.now(clock));
        log.info("Marked certificate {} as sent", certificateId);
    }

    @Transactional
    public void markAsFailed(Long certificateId, String error) {
        certificateRepository.updateSendStatusById(
                certificateId, CertificateSendStatus.FAILED, truncateError(error), LocalDateTime.now(clock));
        log.warn("Marked certificate {} as failed: {}", certificateId, error);
    }

    private String truncateError(String error) {
        if (error == null) {
            return null;
        }
        return error.length() <= Constants.CERTIFICATE_SEND_ERROR_MAX_LENGTH
                ? error
                : error.substring(0, Constants.CERTIFICATE_SEND_ERROR_MAX_LENGTH);
    }

    public void deleteCertificate(Long id) {
        certificateRepository.deleteById(id);
        log.info("Deleted certificate with id: {}", id);
    }
}
