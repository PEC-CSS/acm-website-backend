package com.pecacm.backend.repository;

import com.pecacm.backend.entities.TeamRequest;
import com.pecacm.backend.enums.TeamRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TeamRequestRepository extends JpaRepository<TeamRequest, Integer> {

    @Query("SELECT tr.team.id FROM TeamRequest tr WHERE tr.id = :requestId")
    Optional<Integer> findTeamIdById(@Param("requestId") Integer requestId);

    @Query("SELECT tr FROM TeamRequest tr " +
            "JOIN FETCH tr.team t " +
            "JOIN FETCH t.event " +
            "JOIN FETCH t.lead " +
            "JOIN FETCH tr.user " +
            "WHERE tr.id = :requestId")
    Optional<TeamRequest> findWithDetailsById(@Param("requestId") Integer requestId);

    boolean existsByTeamIdAndUserIdAndStatus(
            Integer teamId,
            Integer userId,
            TeamRequestStatus status
    );

    @Query("SELECT tr FROM TeamRequest tr " +
            "JOIN FETCH tr.team t " +
            "JOIN FETCH t.event " +
            "JOIN FETCH tr.user " +
            "WHERE tr.team.id = :teamId " +
            "ORDER BY tr.createdAt DESC, tr.id DESC")
    List<TeamRequest> findAllWithDetailsByTeamId(@Param("teamId") Integer teamId);

    @Query("SELECT tr FROM TeamRequest tr " +
            "JOIN FETCH tr.team t " +
            "JOIN FETCH t.event " +
            "JOIN FETCH tr.user " +
            "WHERE tr.team.id = :teamId AND tr.status = :status " +
            "ORDER BY tr.createdAt DESC, tr.id DESC")
    List<TeamRequest> findAllWithDetailsByTeamIdAndStatus(
            @Param("teamId") Integer teamId,
            @Param("status") TeamRequestStatus status
    );

    @Query("SELECT tr FROM TeamRequest tr " +
            "JOIN FETCH tr.team t " +
            "JOIN FETCH t.event " +
            "JOIN FETCH tr.user " +
            "WHERE tr.user.id = :userId " +
            "ORDER BY tr.createdAt DESC, tr.id DESC")
    List<TeamRequest> findAllWithDetailsByUserId(@Param("userId") Integer userId);

    @Query("SELECT tr FROM TeamRequest tr " +
            "JOIN FETCH tr.team t " +
            "JOIN FETCH t.event " +
            "JOIN FETCH tr.user " +
            "WHERE tr.user.id = :userId AND tr.status = :status " +
            "ORDER BY tr.createdAt DESC, tr.id DESC")
    List<TeamRequest> findAllWithDetailsByUserIdAndStatus(
            @Param("userId") Integer userId,
            @Param("status") TeamRequestStatus status
    );

    @Modifying(flushAutomatically = true)
    @Query("UPDATE TeamRequest tr SET tr.status = :newStatus, tr.respondedAt = :respondedAt " +
            "WHERE tr.user.id = :userId " +
            "AND tr.team.id IN (SELECT t.id FROM HackathonTeam t WHERE t.event.id = :eventId) " +
            "AND tr.status = :pendingStatus " +
            "AND tr.id <> :excludeRequestId")
    int cancelOtherPendingRequestsForUserInEvent(
            @Param("userId") Integer userId,
            @Param("eventId") Integer eventId,
            @Param("excludeRequestId") Integer excludeRequestId,
            @Param("pendingStatus") TeamRequestStatus pendingStatus,
            @Param("newStatus") TeamRequestStatus newStatus,
            @Param("respondedAt") LocalDateTime respondedAt
    );

    @Modifying(flushAutomatically = true)
    @Query("UPDATE TeamRequest tr SET tr.status = :newStatus, tr.respondedAt = :respondedAt " +
            "WHERE tr.team.id = :teamId AND tr.status = :pendingStatus")
    int updatePendingStatusByTeamId(
            @Param("teamId") Integer teamId,
            @Param("pendingStatus") TeamRequestStatus pendingStatus,
            @Param("newStatus") TeamRequestStatus newStatus,
            @Param("respondedAt") LocalDateTime respondedAt
    );

    void deleteAllByTeamId(Integer teamId);
}
