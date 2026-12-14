package ru.mipt.mediacms.session;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.mipt.mediacms.common.NotFoundException;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final UserSessionRepository repository;
    private final Clock clock;

    public UserSession open(String username, String role, String userAgent, Instant expiresAt) {
        UserSession session = new UserSession(UUID.randomUUID().toString(), username, role,
                userAgent, clock.instant(), expiresAt);
        return repository.save(session);
    }

    public boolean isActive(String sessionId) {
        if (sessionId == null) {
            return false;
        }
        Instant now = clock.instant();
        return repository.findById(sessionId)
                .map(session -> session.isActive(now))
                .orElse(false);
    }

    public List<SessionResponse> activeSessions(String username, String currentSessionId) {
        return repository.findByUsernameAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(username, clock.instant())
                .stream()
                .map(session -> SessionResponse.from(session, currentSessionId))
                .toList();
    }

    public void revoke(String sessionId, String username) {
        UserSession session = repository.findById(sessionId)
                .filter(s -> s.getUsername().equals(username))
                .orElseThrow(() -> new NotFoundException("Сессия " + sessionId + " не найдена"));
        if (session.getRevokedAt() == null) {
            session.setRevokedAt(clock.instant());
            repository.save(session);
        }
    }

    public int revokeAll(String username) {
        Instant now = clock.instant();
        List<UserSession> sessions =
                repository.findByUsernameAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(username, now);
        sessions.forEach(session -> session.setRevokedAt(now));
        repository.saveAll(sessions);
        return sessions.size();
    }
}
