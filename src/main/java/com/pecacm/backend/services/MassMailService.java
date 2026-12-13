package com.pecacm.backend.services;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.enums.CertificateSendStatus;
import com.pecacm.backend.exception.AcmException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MassMailService {

    private final EventService eventService;
    private final CertificateService certificateService;
    private final MassMailLockService lockService;
    private final MassMailWorker massMailWorker;

    public int sendCertificatesForEvent(Integer eventId) {
        Event event = eventService.findById(eventId);
        List<Certificate> certificates = certificateService.findByEventId(eventId);

        if (certificates.isEmpty()) {
            throw new AcmException(ErrorConstants.NO_CERTIFICATES_FOR_EVENT, HttpStatus.BAD_REQUEST);
        }

        acquireLock(eventId);
        try {
            massMailWorker.sendCertificates(event, certificates);
        } catch (RuntimeException e) {
            lockService.release(eventId);
            throw e;
        }
        return (int) certificates.stream()
                .filter(certificate -> certificate.getSendStatus() != CertificateSendStatus.SENT)
                .count();
    }

    public void retryFailedForEvent(Integer eventId) {
        Event event = eventService.findById(eventId);
        acquireLock(eventId);
        try {
            massMailWorker.retryFailed(event);
        } catch (RuntimeException e) {
            lockService.release(eventId);
            throw e;
        }
    }

    private void acquireLock(Integer eventId) {
        if (!lockService.tryAcquire(eventId)) {
            throw new AcmException(ErrorConstants.MASS_MAIL_IN_PROGRESS, HttpStatus.CONFLICT);
        }
    }
}
