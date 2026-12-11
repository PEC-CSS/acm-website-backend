package com.pecacm.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@DiscriminatorValue("TEAM")
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class TeamCertificate extends Certificate {

    @Column(name = "team_name")
    private String teamName;
}
