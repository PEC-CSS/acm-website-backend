package com.pecacm.backend.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.pecacm.backend.enums.Branch;
import com.pecacm.backend.enums.EventStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/*
 * This entity is serialized directly by some endpoints (transactions, support),
 * so everything beyond the basic columns is @JsonIgnore'd and only exposed
 * through EventResponse.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name="events", schema = "public")
@Builder
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", unique = true, nullable = false)
    private Integer id;

    @Column(name = "title", nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    private Branch branch;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    @Column(name="description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "related_link")
    @Builder.Default
    private String relatedLink = "";

    @Column(name = "venue")
    private String venue;

    @Column(name = "ended")
    @Builder.Default
    private boolean ended = false;

<<<<<<< HEAD
    /* Nullable for rows created before this column existed, see getEffectiveStatus() */
    @JsonIgnore
    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 32)
    private EventStatus status;

    @JsonIgnore
    @Column(name = "participant_count")
    private Integer participantCount;

    @JsonIgnore
    @Column(name = "attendance_sheet_link", columnDefinition = "TEXT")
    private String attendanceSheetLink;

    @JsonIgnore
    @ManyToMany
    @JoinTable(name = "event_subgroups", schema = "public",
            joinColumns = @JoinColumn(name = "event_id"),
            inverseJoinColumns = @JoinColumn(name = "subgroup_id"))
    @BatchSize(size = 50)
    @Builder.Default
    private Set<Subgroup> subgroups = new LinkedHashSet<>();

    @JsonIgnore
    @ManyToMany
    @JoinTable(name = "event_organizers", schema = "public",
            joinColumns = @JoinColumn(name = "event_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id"))
    @BatchSize(size = 50)
    @Builder.Default
    private Set<User> organizers = new LinkedHashSet<>();

    @JsonIgnore
    @ManyToMany
    @JoinTable(name = "event_presenters", schema = "public",
            joinColumns = @JoinColumn(name = "event_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id"))
    @BatchSize(size = 50)
    @Builder.Default
    private Set<User> presenters = new LinkedHashSet<>();

    @JsonIgnore
    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC, id ASC")
    @BatchSize(size = 50)
    @Builder.Default
    private List<EventImage> images = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    @Builder.Default
    private List<EventResource> resources = new ArrayList<>();

    /*
     * COMPLETED and CANCELLED are explicit. UPCOMING / ONGOING follow the start date,
     * unless the event was manually marked ONGOING.
     */
    @JsonIgnore
    public EventStatus getEffectiveStatus() {
        if (ended) return EventStatus.COMPLETED;
        if (status == EventStatus.CANCELLED || status == EventStatus.ONGOING) return status;
        if (startDate != null && !startDate.isAfter(LocalDateTime.now())) return EventStatus.ONGOING;
        return EventStatus.UPCOMING;
    }
    @JsonIgnore
    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id")
    private Template template;

    @Column(name = "is_team_event")
    @Builder.Default
    private boolean isTeamEvent = false;

    @Column(name = "team_size")
    private Integer teamSize;
}
