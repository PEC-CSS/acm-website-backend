package com.pecacm.backend.model;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.enums.CertificateType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CertificateRequest {

    @NotBlank(message = ErrorConstants.CERTIFICATE_NAME_REQUIRED)
    private String recipientName;

    @NotBlank(message = ErrorConstants.CERTIFICATE_EMAIL_REQUIRED)
    @Email(message = ErrorConstants.CERTIFICATE_EMAIL_INVALID_MESSAGE)
    private String recipientEmail;

    private String certificateUrl;

    @NotNull(message = "event id is required")
    private Integer eventId;

    private String issueDate;

    private CertificateType certificateType;

    private String teamName;

    private String photoUrl;
}
