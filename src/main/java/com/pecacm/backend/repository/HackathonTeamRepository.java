package com.pecacm.backend.repository;

import com.pecacm.backend.entities.HackathonTeam;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HackathonTeamRepository extends JpaRepository<HackathonTeam, Integer>, JpaSpecificationExecutor<HackathonTeam> {

    /* Locks the team row so concurrent accepts/leaves cannot overflow maxSize or race disband */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM HackathonTeam t JOIN FETCH t.event JOIN FETCH t.lead WHERE t.id = :teamId")
    Optional<HackathonTeam> findByIdForUpdate(@Param("teamId") Integer teamId);

    @Query("SELECT t FROM HackathonTeam t JOIN FETCH t.event JOIN FETCH t.lead WHERE t.id = :teamId")
    Optional<HackathonTeam> findWithDetailsById(@Param("teamId") Integer teamId);

    boolean existsByEventIdAndNameIgnoreCase(Integer eventId, String name);

    boolean existsByEventIdAndNameIgnoreCaseAndIdNot(Integer eventId, String name, Integer id);

    @Query("SELECT DISTINCT t FROM HackathonTeam t " +
            "JOIN FETCH t.event " +
            "JOIN FETCH t.lead " +
            "JOIN TeamMember tm ON tm.team.id = t.id " +
            "WHERE tm.user.id = :userId " +
            "ORDER BY t.createdAt DESC, t.id DESC")
    List<HackathonTeam> findAllByMemberUserId(@Param("userId") Integer userId);
}
