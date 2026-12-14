package ru.mipt.mediacms.session;

import java.time.Instant;

public record SessionResponse(String id, String userAgent, Instant createdAt, Instant expiresAt, boolean current) {

    public static SessionResponse from(UserSession session, String currentSessionId) {
        return new SessionResponse(session.getId(), session.getUserAgent(), session.getCreatedAt(),
                session.getExpiresAt(), session.getId().equals(currentSessionId));
    }
}
