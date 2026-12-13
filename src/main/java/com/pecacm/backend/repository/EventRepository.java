package com.pecacm.backend.repository;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.enums.Branch;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.NonNull;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Integer> {

    List<Event> findByBranch(Branch branch,PageRequest pageRequest);

    /* status is null on rows older than the column, so it cannot be compared with != alone */
    @Query("SELECT e from Event e WHERE e.ended = false AND (e.status IS NULL OR e.status <> com.pecacm.backend.enums.EventStatus.CANCELLED)")
    List<Event> findOngoing(PageRequest pageRequest);

    List<Event> findAllByEndedFalse(PageRequest pageRequest);
    List<Event> findAllByStartDateGreaterThanEqualAndEndDateLessThanEqual(LocalDateTime startDate, LocalDateTime endDate, PageRequest pageRequest);

    List<Event> findAllByStartDateGreaterThanEqualAndEndDateLessThanEqualAndSubgroups_Id(LocalDateTime startDate, LocalDateTime endDate, Integer subgroupId, PageRequest pageRequest);

    List<Event> findTop5ByTitleContainingIgnoreCase(String title);
    Optional<Event> findByTitle(String title);
    boolean existsByTitle(String title);
    boolean existsByTemplateId(Long templateId);

    @Override
    @EntityGraph(attributePaths = "template")
    @NonNull
    Optional<Event> findById(@NonNull Integer id);

    @Query("SELECT CASE WHEN TYPE(e) = TeamEvent THEN true ELSE false END FROM Event e WHERE e.id = :eventId")
    Optional<Boolean> isTeamEventById(@Param("eventId") Integer eventId);

    @Query("SELECT e from Event e WHERE e.startDate > :currDateTime AND (e.status IS NULL OR e.status <> com.pecacm.backend.enums.EventStatus.CANCELLED) ORDER BY e.startDate ASC LIMIT 1")
    Optional<Event> getNearestEvent(@Param("currDateTime") LocalDateTime currDate);

    @Modifying
    @Query("UPDATE Event e SET e.mailing = true, e.mailingStartedAt = :now " +
            "WHERE e.id = :eventId AND e.mailing = false")
    int acquireMailingLock(@Param("eventId") Integer eventId, @Param("now") LocalDateTime now);

    @Modifying
    @Query("UPDATE Event e SET e.mailing = true, e.mailingStartedAt = :now " +
            "WHERE e.id = :eventId AND e.mailing = true " +
            "AND (e.mailingStartedAt IS NULL OR e.mailingStartedAt < :staleBefore)")
    int acquireStaleMailingLock(@Param("eventId") Integer eventId,
                                @Param("now") LocalDateTime now,
                                @Param("staleBefore") LocalDateTime staleBefore);

    @Modifying
    @Query("UPDATE Event e SET e.mailingStartedAt = :now WHERE e.id = :eventId AND e.mailing = true")
    int refreshMailingLock(@Param("eventId") Integer eventId, @Param("now") LocalDateTime now);

    @Modifying
    @Query("UPDATE Event e SET e.mailing = false, e.mailingStartedAt = null WHERE e.id = :eventId")
    int releaseMailingLock(@Param("eventId") Integer eventId);
}
