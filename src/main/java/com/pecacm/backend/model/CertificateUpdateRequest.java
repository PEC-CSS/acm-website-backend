package com.pecacm.backend.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.pecacm.backend.enums.CertificateType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@NoArgsConstructor
@SuperBuilder
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "certificateKind")
@JsonSubTypes({
        @JsonSubTypes.Type(value = IndividualCertificateUpdateRequest.class, name = "INDIVIDUAL"),
        @JsonSubTypes.Type(value = TeamCertificateUpdateRequest.class, name = "TEAM")
})
public abstract class CertificateUpdateRequest {

    private String recipientName;

    @Email(message = "Invalid email format")
    private String recipientEmail;

    private String certificateUrl;

    @NotNull(message = "event id is required")
    private Integer eventId;

    private String issueDate;

    private CertificateType certificateType;

    private String photoUrl;
}
