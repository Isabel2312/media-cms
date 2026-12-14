package ru.mipt.mediacms.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mipt.mediacms.auth.dto.LoginRequest;
import ru.mipt.mediacms.auth.dto.MeResponse;
import ru.mipt.mediacms.auth.dto.RegisterRequest;
import ru.mipt.mediacms.auth.dto.TokenResponse;
import ru.mipt.mediacms.config.OpenApiConfig;
import ru.mipt.mediacms.security.SecurityConfig;
import ru.mipt.mediacms.session.SessionResponse;
import ru.mipt.mediacms.session.SessionService;
import ru.mipt.mediacms.user.UserResponse;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Аутентификация", description = "Регистрация, вход, выход и управление сессиями")
public class AuthController {

    private final AuthService authService;
    private final SessionService sessionService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Регистрация нового пользователя (роль USER)")
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Вход: открывает сессию и возвращает JWT access token")
    public TokenResponse login(@Valid @RequestBody LoginRequest request,
                               @RequestHeader(value = HttpHeaders.USER_AGENT, required = false) String userAgent) {
        return authService.login(request, userAgent);
    }

    @GetMapping("/me")
    @Operation(summary = "Текущий пользователь")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        return new MeResponse(jwt.getSubject(), jwt.getClaimAsStringList(SecurityConfig.ROLES_CLAIM).stream()
                .map(role -> "ROLE_" + role)
                .toList());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Выход: завершает текущую сессию, токен перестаёт действовать")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public void logout(@AuthenticationPrincipal Jwt jwt) {
        sessionService.revoke(jwt.getId(), jwt.getSubject());
    }

    @GetMapping("/sessions")
    @Operation(summary = "Активные сессии текущего пользователя")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public List<SessionResponse> sessions(@AuthenticationPrincipal Jwt jwt) {
        return sessionService.activeSessions(jwt.getSubject(), jwt.getId());
    }

    @DeleteMapping("/sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Завершить одну из своих сессий")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public void revokeSession(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        sessionService.revoke(id, jwt.getSubject());
    }
}
