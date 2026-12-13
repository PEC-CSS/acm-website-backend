package com.pecacm.backend.entities;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.enums.CertificateSendStatus;
import com.pecacm.backend.enums.CertificateType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
@Table(name = "certificates", uniqueConstraints = @UniqueConstraint(
        name = "uq_certificates_event_recipient",
        columnNames = {"event_id", "recipient_email"}))
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "certificate_kind", discriminatorType = DiscriminatorType.STRING, length = 31)
public abstract class Certificate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = ErrorConstants.CERTIFICATE_NAME_REQUIRED)
    @Column(name = "recipient_name")
    private String recipientName;

    @NotBlank(message = ErrorConstants.CERTIFICATE_EMAIL_REQUIRED)
    @Email(message = ErrorConstants.CERTIFICATE_EMAIL_INVALID_MESSAGE)
    @Column(name = "recipient_email")
    private String recipientEmail;

    @Column(name = "certificate_url")
    private String certificateUrl;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "event_id")
    private Event event;

    @Column(name = "issue_date")
    private String issueDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "certificate_type")
    @Builder.Default
    private CertificateType certificateType = CertificateType.PARTICIPATION;

    @Size(max = 1024, message = ErrorConstants.PHOTO_URL_TOO_LONG)
    @Pattern(regexp = "^$|" + Constants.PHOTO_URL_PATTERN, message = ErrorConstants.PHOTO_URL_NOT_PUBLIC_HTTPS)
    @Column(name = "photo_url", length = 1024)
    private String photoUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "send_status")
    @Builder.Default
    private CertificateSendStatus sendStatus = CertificateSendStatus.PENDING;

    @Column(name = "send_error", length = 1000)
    @Builder.Default
    private String sendError=null;

    @Column(name = "last_attempt_at")
    @Builder.Default
    private LocalDateTime lastAttemptAt=null;

    public String generateCertificateDownloadName() {
        String sanitizedRecipientName = recipientName.replaceAll("[^a-zA-Z0-9]", "_");
        return String.format("%s_%s.pdf", sanitizedRecipientName, certificateType.name());
    }
}
