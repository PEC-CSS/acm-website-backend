package com.pecacm.backend.util;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.enums.CertificateType;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class TeamCertificateCsvParser extends CertificateCsvParser {

    private final InputStream csvStream;
    private final Integer teamSize;

    @Override
    public List<Certificate> parse() {
        return parseRows(csvStream, row -> parseTeamRow(teamSize, row));
    }

    private static List<Certificate> parseTeamRow(Integer teamSize, String[] row) {
        if (row.length < 3) {
            throw new IllegalArgumentException(ErrorConstants.CSV_TEAM_COLUMNS_REQUIRED);
        }

        String teamName = cell(row, 0);
        if (teamName.isEmpty()) {
            throw new IllegalArgumentException(ErrorConstants.TEAM_NAME_REQUIRED);
        }

        List<String> members = splitSemicolon(cell(row, 1));
        List<String> emails = splitSemicolon(cell(row, 2));

        if (members.isEmpty()) {
            throw new IllegalArgumentException(String.format(ErrorConstants.TEAM_MEMBERS_EMPTY, teamName));
        }
        if (members.size() != emails.size()) {
            throw new IllegalArgumentException(String.format(ErrorConstants.TEAM_MEMBER_EMAIL_MISMATCH,
                    teamName, members.size(), emails.size()));
        }
        if (teamSize != null && members.size() != teamSize) {
            throw new IllegalArgumentException(String.format(ErrorConstants.TEAM_SIZE_MISMATCH,
                    teamName, members.size(), teamSize));
        }

        CertificateType type = CertificateType.fromCsvValue(cell(row, 3));
        List<String> photos = splitSemicolon(cell(row, 4));
        if (photos.size() > 1 && photos.size() != members.size()) {
            throw new IllegalArgumentException(String.format(ErrorConstants.TEAM_PHOTO_COUNT_MISMATCH,
                    teamName, photos.size(), members.size()));
        }

        List<Certificate> certificates = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            String member = members.get(i);
            String email = emails.get(i);
            String photoUrl = photos.isEmpty() ? null : photos.size() == 1 ? photos.get(0) : photos.get(i);

            Certificate certificate = TeamCertificate.builder()
                    .recipientName(member)
                    .recipientEmail(email)
                    .issueDate(LocalDate.now().toString())
                    .certificateType(type)
                    .photoUrl(blankToNull(photoUrl))
                    .teamName(teamName)
                    .build();
            validate(certificate);
            certificates.add(certificate);
        }
        return certificates;
    }
}
