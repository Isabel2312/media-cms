package ru.mipt.mediacms.session;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import ru.mipt.mediacms.common.NotFoundException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    private static final Instant NOW = Instant.parse("2025-12-14T10:00:00Z");
    private static final Instant LATER = NOW.plus(Duration.ofHours(1));

    @Mock
    private UserSessionRepository repository;

    private SessionService sessionService;

    @BeforeEach
    void setUp() {
        sessionService = new SessionService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void openStoresNewSession() {
        when(repository.save(any(UserSession.class))).thenAnswer(inv -> inv.getArgument(0));

        UserSession session = sessionService.open("alice", "USER", "curl/8", LATER);

        assertThat(session.getId()).isNotBlank();
        assertThat(session.getUsername()).isEqualTo("alice");
        assertThat(session.getRole()).isEqualTo("USER");
        assertThat(session.getUserAgent()).isEqualTo("curl/8");
        assertThat(session.getCreatedAt()).isEqualTo(NOW);
        assertThat(session.getExpiresAt()).isEqualTo(LATER);
        assertThat(session.getRevokedAt()).isNull();
    }

    @Test
    void sessionIsActiveOnlyWhenNotRevokedAndNotExpired() {
        UserSession active = session("s1", LATER);
        UserSession expired = session("s2", NOW.minusSeconds(1));
        UserSession revoked = session("s3", LATER);
        revoked.setRevokedAt(NOW);
        when(repository.findById("s1")).thenReturn(Optional.of(active));
        when(repository.findById("s2")).thenReturn(Optional.of(expired));
        when(repository.findById("s3")).thenReturn(Optional.of(revoked));
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThat(sessionService.isActive("s1")).isTrue();
        assertThat(sessionService.isActive("s2")).isFalse();
        assertThat(sessionService.isActive("s3")).isFalse();
        assertThat(sessionService.isActive("missing")).isFalse();
        assertThat(sessionService.isActive(null)).isFalse();
    }

    @Test
    void activeSessionsMarkCurrentOne() {
        when(repository.findByUsernameAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc("alice", NOW))
                .thenReturn(List.of(session("s1", LATER), session("s2", LATER)));

        List<SessionResponse> result = sessionService.activeSessions("alice", "s2");

        assertThat(result).extracting(SessionResponse::id).containsExactly("s1", "s2");
        assertThat(result).extracting(SessionResponse::current).containsExactly(false, true);
    }

    @Test
    void revokeMarksOwnSession() {
        UserSession session = session("s1", LATER);
        when(repository.findById("s1")).thenReturn(Optional.of(session));

        sessionService.revoke("s1", "alice");

        assertThat(session.getRevokedAt()).isEqualTo(NOW);
        verify(repository).save(session);
    }

    @Test
    void revokeOfAlreadyRevokedSessionDoesNothing() {
        UserSession session = session("s1", LATER);
        session.setRevokedAt(NOW.minusSeconds(60));
        when(repository.findById("s1")).thenReturn(Optional.of(session));

        sessionService.revoke("s1", "alice");

        verify(repository, never()).save(any());
    }

    @Test
    void cannotRevokeForeignSession() {
        when(repository.findById("s1")).thenReturn(Optional.of(session("s1", LATER)));

        assertThatThrownBy(() -> sessionService.revoke("s1", "bob")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void revokeAllMarksEveryActiveSession() {
        List<UserSession> sessions = List.of(session("s1", LATER), session("s2", LATER));
        when(repository.findByUsernameAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc("alice", NOW))
                .thenReturn(sessions);

        int revoked = sessionService.revokeAll("alice");

        assertThat(revoked).isEqualTo(2);
        assertThat(sessions).allSatisfy(s -> assertThat(s.getRevokedAt()).isEqualTo(NOW));
        verify(repository).saveAll(sessions);
    }

    @Test
    void validatorRejectsTokenOfInactiveSession() {
        when(repository.findById("s1")).thenReturn(Optional.of(session("s1", LATER)));
        when(repository.findById("s2")).thenReturn(Optional.empty());
        ActiveSessionValidator validator = new ActiveSessionValidator(sessionService);

        assertThat(validator.validate(jwt("s1")).hasErrors()).isFalse();
        assertThat(validator.validate(jwt("s2")).hasErrors()).isTrue();
    }

    private static UserSession session(String id, Instant expiresAt) {
        return new UserSession(id, "alice", "USER", "test", NOW.minusSeconds(10), expiresAt);
    }

    private static Jwt jwt(String id) {
        return Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .jti(id)
                .subject("alice")
                .build();
    }
}
