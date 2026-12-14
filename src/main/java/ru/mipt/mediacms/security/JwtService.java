package ru.mipt.mediacms.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import ru.mipt.mediacms.auth.dto.TokenResponse;
import ru.mipt.mediacms.config.AppProperties;
import ru.mipt.mediacms.session.SessionService;
import ru.mipt.mediacms.session.UserSession;
import ru.mipt.mediacms.user.AppUser;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class JwtService {

    private static final String ISSUER = "media-cms";

    private final JwtEncoder jwtEncoder;
    private final AppProperties properties;
    private final SessionService sessionService;
    private final Clock clock;

    public TokenResponse issueToken(AppUser user, String userAgent) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(properties.jwt().ttl());
        UserSession session = sessionService.open(user.getUsername(), user.getRole().name(), userAgent, expiresAt);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(session.getId())
                .issuer(ISSUER)
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(SecurityConfig.ROLES_CLAIM, List.of(user.getRole().name()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", expiresAt, session.getId());
    }
}
