package com.pecacm.backend.util;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.enums.CertificateType;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class IndividualCertificateCsvParser extends CertificateCsvParser {

    private final InputStream csvStream;

    @Override
    public List<Certificate> parse() {
        return parseRows(csvStream, row -> List.of(parseIndividualRow(row)));
    }

    private static Certificate parseIndividualRow(String[] row) {
        if (row.length < 2) {
            throw new IllegalArgumentException(ErrorConstants.CSV_INDIVIDUAL_COLUMNS_REQUIRED);
        }

        String name = cell(row, 0);
        String email = cell(row, 1);
        CertificateType type = CertificateType.fromCsvValue(cell(row, 2));
        String photoUrl = cell(row, 3);

        Certificate certificate = IndividualCertificate.builder()
                .recipientName(name)
                .recipientEmail(email)
                .issueDate(LocalDate.now().toString())
                .certificateType(type)
                .photoUrl(blankToNull(photoUrl))
                .build();
        validate(certificate);
        return certificate;
    }
}
