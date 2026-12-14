package ru.mipt.mediacms.session;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ActiveSessionValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error INACTIVE_SESSION =
            new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "Session is revoked or expired", null);

    private final SessionService sessionService;

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        return sessionService.isActive(jwt.getId())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(INACTIVE_SESSION);
    }
}
