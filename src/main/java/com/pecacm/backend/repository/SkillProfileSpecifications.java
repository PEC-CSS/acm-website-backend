package com.pecacm.backend.repository;

import com.pecacm.backend.entities.SkillProfile;
import com.pecacm.backend.entities.TeamMember;
import com.pecacm.backend.entities.User;
import com.pecacm.backend.enums.ExperienceLevel;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class SkillProfileSpecifications {

    private SkillProfileSpecifications() {
    }

    public static Specification<SkillProfile> withFilters(
            Set<String> skills,
            ExperienceLevel experienceLevel,
            Boolean lookingForTeam,
            Integer excludeEventId
    ) {
        return (root, query, cb) -> {
            Class<?> resultType = query.getResultType();
            if (resultType != Long.class && resultType != long.class) {
                root.fetch("user", JoinType.INNER);
            }

            List<Predicate> predicates = new ArrayList<>();
            Path<User> userPath = root.get("user");
            predicates.add(cb.isTrue(userPath.get("verified")));

            if (lookingForTeam != null) {
                predicates.add(cb.equal(root.get("lookingForTeam"), lookingForTeam));
            }
            if (experienceLevel != null) {
                predicates.add(cb.equal(root.get("experienceLevel"), experienceLevel));
            }
            if (skills != null && !skills.isEmpty()) {
                SetJoin<SkillProfile, String> skillJoin = root.joinSet("skills", JoinType.INNER);
                predicates.add(skillJoin.in(skills));
                query.distinct(true);
            }
            if (excludeEventId != null) {
                Subquery<Integer> memberSubquery = query.subquery(Integer.class);
                Root<TeamMember> memberRoot = memberSubquery.from(TeamMember.class);
                memberSubquery.select(memberRoot.get("user").get("id"))
                        .where(cb.equal(memberRoot.get("event").get("id"), excludeEventId));
                predicates.add(cb.not(userPath.get("id").in(memberSubquery)));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
