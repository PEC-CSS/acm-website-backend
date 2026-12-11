package com.pecacm.backend.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@NoArgsConstructor
@SuperBuilder
public class TeamCertificateUpdateRequest extends CertificateUpdateRequest {

    private String teamName;
}
