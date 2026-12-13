package com.pecacm.backend.mapper;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.response.CertificateResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", imports = TeamCertificate.class)
public interface CertificateMapper {

    @Mapping(target = "eventId", source = "event.id")
    @Mapping(target = "eventTitle", source = "event.title")
    @Mapping(target = "teamName", expression = "java(certificate instanceof TeamCertificate teamCertificate ? teamCertificate.getTeamName() : null)")
    CertificateResponse toResponse(Certificate certificate);
}
