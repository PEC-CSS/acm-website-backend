package com.pecacm.backend.services;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.ExternalCertificateBatch;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.exception.CertificateImportException;
import com.pecacm.backend.repository.ExternalCertificateBatchRepository;
import com.pecacm.backend.util.CertificateCsvParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalCertificateStore {

    private final ExternalCertificateBatchRepository repository;

    public void save(Integer eventId, List<Certificate> certificates) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            CertificateCsvParser.writeStored(certificates, output);
        } catch (IOException e) {
            throw new AcmException(ErrorConstants.EXTERNAL_CSV_WRITE_FAILED + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }

        repository.save(new ExternalCertificateBatch(eventId, output.toString(StandardCharsets.UTF_8)));
        log.info("Stored {} external certificate recipient(s) for event {}", certificates.size(), eventId);
    }

    public List<Certificate> load(Integer eventId, Event event) {
        return repository.findById(eventId)
                .map(batch -> parse(batch, event))
                .orElseGet(List::of);
    }

    public List<Certificate> load(Event event) {
        return load(event.getId(), event);
    }

    private List<Certificate> parse(ExternalCertificateBatch batch, Event event) {
        try {
            List<Certificate> certificates = CertificateCsvParser.parseStored(
                    new ByteArrayInputStream(batch.getCsvContent().getBytes(StandardCharsets.UTF_8)));
            certificates.forEach(certificate -> certificate.setEvent(event));
            return certificates;
        } catch (CertificateImportException e) {
            throw new AcmException(ErrorConstants.EXTERNAL_CSV_READ_FAILED + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Removes the stored batch, called once every external recipient has been
     * mailed.
     */
    public void delete(Integer eventId) {
        repository.deleteById(eventId);
        log.info("Removed external certificate batch for event {} - everyone has been mailed", eventId);
    }
}
