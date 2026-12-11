package com.pecacm.backend.services;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.exception.AcmException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MassMailService {

    private final EventService eventService;
    private final CertificateService certificateService;
    private final ExternalCertificateStore externalCertificateStore;
    private final MassMailWorker massMailWorker;

    public int sendCertificatesForEvent(Integer eventId) {
        Event event = eventService.findById(eventId);
        List<Certificate> storedCertificates = certificateService.findByEventId(eventId);
        List<Certificate> externalCertificates = externalCertificateStore.load(event);

        if (storedCertificates.isEmpty() && externalCertificates.isEmpty()) {
            throw new AcmException(ErrorConstants.NO_CERTIFICATES_FOR_EVENT, HttpStatus.BAD_REQUEST);
        }

        massMailWorker.sendCertificates(event, storedCertificates, externalCertificates);
        return storedCertificates.size() + externalCertificates.size();
    }

    public void retryFailedForEvent(Integer eventId) {
        Event event = eventService.findById(eventId);
        massMailWorker.retryFailed(event);
    }
}
