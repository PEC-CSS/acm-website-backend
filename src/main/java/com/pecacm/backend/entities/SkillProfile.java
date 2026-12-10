package com.pecacm.backend.entities;

import com.pecacm.backend.enums.ExperienceLevel;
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
        name = "skill_profiles",
        schema = "public",
        indexes = {
                @Index(name = "idx_skill_profiles_looking_exp", columnList = "looking_for_team, experience_level")
        }
)
public class SkillProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "experience_level", nullable = false, length = 32)
    private ExperienceLevel experienceLevel;

    @Column(name = "bio", length = 500)
    private String bio;

    @Column(name = "looking_for_team", nullable = false)
    @Builder.Default
    private Boolean lookingForTeam = true;

    @ElementCollection
    @CollectionTable(
            name = "skill_profile_skills",
            schema = "public",
            joinColumns = @JoinColumn(name = "profile_id")
    )
    @Column(name = "skill", nullable = false, length = 64)
    @BatchSize(size = 50)
    @Builder.Default
    private Set<String> skills = new LinkedHashSet<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
