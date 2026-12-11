package com.pecacm.backend.repository;

import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.HackathonTeam;
import com.pecacm.backend.entities.TeamMember;
import com.pecacm.backend.enums.EventStatus;
import com.pecacm.backend.enums.TeamStatus;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class HackathonTeamSpecifications {

    private HackathonTeamSpecifications() {
    }

    public static Specification<HackathonTeam> openTeamsWithFilters(
            Integer eventId,
            Set<String> skills,
            Integer minOpenSpots,
            Integer maxSize,
            LocalDateTime now
    ) {
        return (root, query, cb) -> {
            Class<?> resultType = query.getResultType();
            if (resultType != Long.class && resultType != long.class) {
                root.fetch("event", JoinType.INNER);
                root.fetch("lead", JoinType.INNER);
            }

            List<Predicate> predicates = new ArrayList<>();
            Path<Event> eventPath = root.get("event");
            predicates.add(cb.equal(root.get("status"), TeamStatus.OPEN));
            predicates.add(cb.isFalse(eventPath.get("ended")));
            predicates.add(cb.or(
                    cb.isNull(eventPath.get("status")),
                    cb.and(
                            cb.notEqual(eventPath.get("status"), EventStatus.ONGOING),
                            cb.notEqual(eventPath.get("status"), EventStatus.CANCELLED)
                    )
            ));
            predicates.add(cb.or(
                    cb.isNull(eventPath.get("startDate")),
                    cb.greaterThan(eventPath.get("startDate"), now)
            ));

            if (eventId != null) {
                predicates.add(cb.equal(eventPath.get("id"), eventId));
            }
            if (maxSize != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("maxSize"), maxSize));
            }
            if (minOpenSpots != null) {
                Subquery<Long> memberCountSubquery = query.subquery(Long.class);
                Root<TeamMember> memberRoot = memberCountSubquery.from(TeamMember.class);
                memberCountSubquery.select(cb.count(memberRoot))
                        .where(cb.equal(memberRoot.get("team").get("id"), root.get("id")));
                predicates.add(cb.le(
                        memberCountSubquery,
                        cb.diff(root.<Integer>get("maxSize"), minOpenSpots)
                ));
            }
            if (skills != null && !skills.isEmpty()) {
                SetJoin<HackathonTeam, String> skillJoin = root.joinSet("neededSkills", JoinType.INNER);
                predicates.add(skillJoin.in(skills));
                query.distinct(true);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
