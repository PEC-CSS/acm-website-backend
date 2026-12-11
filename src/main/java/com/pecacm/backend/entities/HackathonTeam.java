package com.pecacm.backend.entities;

import com.pecacm.backend.enums.TeamStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(
        name = "hackathon_teams",
        schema = "public",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_hackathon_teams_event_name", columnNames = {"event_id", "name"})
        },
        indexes = {
                @Index(name = "idx_hackathon_teams_event_status", columnList = "event_id, status"),
                @Index(name = "idx_hackathon_teams_lead", columnList = "lead_id")
        }
)
public class HackathonTeam {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_id", nullable = false)
    private User lead;

    @Column(name = "description", length = 1000)
    private String description;

    @ElementCollection
    @CollectionTable(
            name = "hackathon_team_needed_skills",
            schema = "public",
            joinColumns = @JoinColumn(name = "team_id")
    )
    @Column(name = "skill", nullable = false, length = 64)
    @BatchSize(size = 50)
    @Builder.Default
    private Set<String> neededSkills = new LinkedHashSet<>();

    @Column(name = "max_size", nullable = false)
    private Integer maxSize;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    @Builder.Default
    private TeamStatus status = TeamStatus.OPEN;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
