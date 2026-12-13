package com.pecacm.backend.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.enums.Branch;
import com.pecacm.backend.enums.EventStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.BatchSize;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
@Table(name = "events", schema = "public")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "event_type", discriminatorType = DiscriminatorType.STRING,
        columnDefinition = "varchar(31) not null default 'INDIVIDUAL'")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", unique = true, nullable = false)
    private Integer id;

    @NotBlank(message = ErrorConstants.EVENT_TITLE_REQUIRED)
    @Column(name = "title", nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    private Branch branch;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    @NotBlank(message = ErrorConstants.EVENT_DESCRIPTION_REQUIRED)
    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "related_link")
    @Builder.Default
    private String relatedLink = "";

    @Column(name = "venue")
    private String venue;

    @Column(name = "ended")
    @Builder.Default
    private boolean ended = false;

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

    @JsonIgnore
    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id")
    private Template template;

    @JsonIgnore
    @Column(name = "mailing", nullable = false, columnDefinition = "boolean not null default false")
    @Builder.Default
    private boolean mailing = false;

    @JsonIgnore
    @Column(name = "mailing_started_at")
    private LocalDateTime mailingStartedAt;

    public void setStartDate(LocalDateTime startDate) {
        if (startDate != null && endDate != null && !endDate.isAfter(startDate)) {
            throw new IllegalArgumentException(ErrorConstants.EVENT_END_AFTER_START);
        }
        this.startDate = startDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        if (endDate != null && startDate != null && !endDate.isAfter(startDate)) {
            throw new IllegalArgumentException(ErrorConstants.EVENT_END_AFTER_START);
        }
        this.endDate = endDate;
    }

    @JsonIgnore
    @AssertTrue(message = ErrorConstants.EVENT_END_AFTER_START)
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || endDate.isAfter(startDate);
    }

    @JsonIgnore
    public EventStatus getEffectiveStatus() {
        if (ended) return EventStatus.COMPLETED;
        if (status == EventStatus.CANCELLED || status == EventStatus.ONGOING) return status;
        if (startDate != null && !startDate.isAfter(LocalDateTime.now())) return EventStatus.ONGOING;
        return EventStatus.UPCOMING;
    }

    @JsonIgnore
    public boolean isTeamEvent() {
        return this instanceof TeamEvent;
    }

    @JsonIgnore
    public Integer getTeamSize() {
        return this instanceof TeamEvent teamEvent ? teamEvent.getTeamSize() : null;
    }
}
