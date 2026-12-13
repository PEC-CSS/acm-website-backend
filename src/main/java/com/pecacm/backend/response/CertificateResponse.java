package com.pecacm.backend.response;

import com.pecacm.backend.enums.CertificateSendStatus;
import com.pecacm.backend.enums.CertificateType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CertificateResponse {

    private Long id;

    private String recipientName;

    private String recipientEmail;

    private String certificateUrl;

    private Integer eventId;

    private String eventTitle;

    private String issueDate;

    private CertificateType certificateType;

    private String teamName;

    private String photoUrl;

    private CertificateSendStatus sendStatus;

    private String sendError;

    private LocalDateTime lastAttemptAt;
}
