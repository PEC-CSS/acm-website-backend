package com.pecacm.backend.repository;

import com.pecacm.backend.entities.TeamMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeamMemberRepository extends JpaRepository<TeamMember, Integer> {

    boolean existsByEventIdAndUserId(Integer eventId, Integer userId);

    boolean existsByTeamIdAndUserId(Integer teamId, Integer userId);

    long countByTeamId(Integer teamId);

    @Query("SELECT tm FROM TeamMember tm JOIN FETCH tm.user WHERE tm.team.id IN :teamIds ORDER BY tm.joinedAt ASC, tm.id ASC")
    List<TeamMember> findAllWithUserByTeamIdIn(@Param("teamIds") List<Integer> teamIds);

    Optional<TeamMember> findByTeamIdAndUserId(Integer teamId, Integer userId);

    void deleteAllByTeamId(Integer teamId);
}
