package com.pecacm.backend.response;

import com.pecacm.backend.entities.TeamMember;
import com.pecacm.backend.entities.User;

import java.time.LocalDateTime;
import java.util.Objects;

public record TeamMemberResponse(
        Integer userId,
        String name,
        String dp,
        String branch,
        Integer batch,
        boolean lead,
        LocalDateTime joinedAt
) {
    public static TeamMemberResponse from(TeamMember member, Integer leadId) {
        User user = member.getUser();
        return new TeamMemberResponse(
                user.getId(),
                user.getName(),
                user.getDp(),
                user.getBranch(),
                user.getBatch(),
                Objects.equals(user.getId(), leadId),
                member.getJoinedAt()
        );
    }
}
