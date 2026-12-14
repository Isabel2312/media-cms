package ru.mipt.mediacms.session;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "user_sessions")
@CompoundIndex(name = "username_expires_idx", def = "{'username': 1, 'expiresAt': -1}")
@Getter
@Setter
@NoArgsConstructor
public class UserSession {

    @Id
    private String id;

    private String username;

    private String role;

    private String userAgent;

    private Instant createdAt;

    @Indexed(name = "expires_ttl_idx", expireAfter = "0s")
    private Instant expiresAt;

    private Instant revokedAt;

    public UserSession(String id, String username, String role, String userAgent, Instant createdAt, Instant expiresAt) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.userAgent = userAgent;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public boolean isActive(Instant now) {
        return revokedAt == null && expiresAt.isAfter(now);
    }
}
