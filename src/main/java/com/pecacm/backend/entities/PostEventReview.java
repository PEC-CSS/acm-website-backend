package com.pecacm.backend.entities;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "post_event_reviews", schema = "public")
@Builder
public class PostEventReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Event event;

    @Column(name = "went_well", columnDefinition = "TEXT")
    private String wentWell;

    @Column(name = "problems_faced", columnDefinition = "TEXT")
    private String problemsFaced;

    @Column(name = "improvements", columnDefinition = "TEXT")
    private String improvements;

    @Column(name = "general_notes", columnDefinition = "TEXT")
    private String generalNotes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
