package com.pecacm.backend.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.Optional;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.enums.Branch;

/**
 * Common state and behaviour shared by every kind of event.
 *
 * <p>Events are modelled as a JOINED inheritance hierarchy with a discriminator column, so that each concrete event type has its own table with its own fields, but all events share the same primary key space and can be queried polymorphically.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
@Table(name = "events", schema = "public")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "event_type", discriminatorType = DiscriminatorType.STRING)
public abstract class Event {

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

    public void setStartDate(LocalDateTime startDate) {
        if (startDate != null && endDate != null && !endDate.isAfter(startDate)) {
            throw new IllegalArgumentException(ErrorConstants.EVENT_END_AFTER_START);
        }
        this.startDate = startDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        if (startDate != null && endDate != null && !endDate.isAfter(startDate)) {
            throw new IllegalArgumentException(ErrorConstants.EVENT_END_AFTER_START);
        }
        this.endDate = endDate;
    }


    @JsonIgnore
    @AssertTrue(message = ErrorConstants.EVENT_END_AFTER_START)
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || endDate.isAfter(startDate);
    }

    @NotBlank(message = ErrorConstants.EVENT_DESCRIPTION_REQUIRED)
    @Column(name="description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "related_link")
    @Builder.Default
    private String relatedLink = "";

    @Column(name = "venue")
    private String venue;

    @Column(name = "ended")
    @Builder.Default
    private boolean ended = false;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id")
    private Optional<Template> template;

    @Column(name = "mailing")
    @Builder.Default
    private boolean mailing = false;

    @Column(name = "mailing_started_at")
    private LocalDateTime mailingStartedAt;
}
