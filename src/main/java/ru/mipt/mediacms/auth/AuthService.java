package ru.mipt.mediacms.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mipt.mediacms.auth.dto.LoginRequest;
import ru.mipt.mediacms.auth.dto.RegisterRequest;
import ru.mipt.mediacms.auth.dto.TokenResponse;
import ru.mipt.mediacms.common.ConflictException;
import ru.mipt.mediacms.security.JwtService;
import ru.mipt.mediacms.security.Role;
import ru.mipt.mediacms.user.AppUser;
import ru.mipt.mediacms.user.UserRepository;
import ru.mipt.mediacms.user.UserResponse;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new ConflictException("Пользователь '" + request.username() + "' уже существует");
        }
        AppUser user = new AppUser(request.username(), passwordEncoder.encode(request.password()), Role.USER);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request, String userAgent) {
        AppUser user = userRepository.findByUsername(request.username())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Неверное имя пользователя или пароль"));
        return jwtService.issueToken(user, userAgent);
    }
}
