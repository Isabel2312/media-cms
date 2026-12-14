package ru.mipt.mediacms.session;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface UserSessionRepository extends MongoRepository<UserSession, String> {

    List<UserSession> findByUsernameAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(String username, Instant now);
}
