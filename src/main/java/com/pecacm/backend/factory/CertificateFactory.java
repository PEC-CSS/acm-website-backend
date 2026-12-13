package com.pecacm.backend.factory;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualCertificate;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.enums.CertificateType;
import com.pecacm.backend.model.CertificateRequest;

public final class CertificateFactory {

    private CertificateFactory() {
    }

    public static Certificate createFor(CertificateRequest request, Event event, boolean teamEvent) {
        CertificateType certificateType = request.getCertificateType() == null
                ? CertificateType.PARTICIPATION
                : request.getCertificateType();
        if (teamEvent) {
            return TeamCertificate.builder()
                    .recipientName(request.getRecipientName())
                    .recipientEmail(request.getRecipientEmail())
                    .certificateUrl(request.getCertificateUrl())
                    .event(event)
                    .issueDate(request.getIssueDate())
                    .certificateType(certificateType)
                    .photoUrl(request.getPhotoUrl())
                    .teamName(request.getTeamName())
                    .build();
        }
        return IndividualCertificate.builder()
                .recipientName(request.getRecipientName())
                .recipientEmail(request.getRecipientEmail())
                .certificateUrl(request.getCertificateUrl())
                .event(event)
                .issueDate(request.getIssueDate())
                .certificateType(certificateType)
                .photoUrl(request.getPhotoUrl())
                .build();
    }
}
