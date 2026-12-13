package com.pecacm.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "team_events", schema = "public")
@PrimaryKeyJoinColumn(name = "id")
@DiscriminatorValue("TEAM")
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class TeamEvent extends Event {

    @Column(name = "team_size")
    private Integer teamSize;

    @Column(name = "team_name")
    private String teamName;
}
