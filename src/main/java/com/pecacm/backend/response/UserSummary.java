package com.pecacm.backend.response;

import com.pecacm.backend.entities.User;

/* The only user data exposed on events, which are publicly readable: no email or other details */
public record UserSummary(Integer id, String name, String dp) {
    public static UserSummary from(User user) {
        return new UserSummary(user.getId(), user.getName(), user.getDp());
    }
}
