package com.pecacm.backend.model;

public record TeamInviteRequest(
        Integer userId,
        String message
) {
}
