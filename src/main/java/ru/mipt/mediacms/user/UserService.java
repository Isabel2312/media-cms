package ru.mipt.mediacms.user;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mipt.mediacms.common.NotFoundException;
import ru.mipt.mediacms.security.Role;
import ru.mipt.mediacms.session.SessionService;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final SessionService sessionService;

    @Transactional(readOnly = true)
    public Page<UserResponse> findAll(Pageable pageable) {
        return userRepository.findAll(pageable).map(UserResponse::from);
    }

    @Transactional
    public UserResponse changeRole(Long id, Role role) {
        AppUser user = getOrThrow(id);
        user.setRole(role);
        AppUser saved = userRepository.save(user);
        sessionService.revokeAll(saved.getUsername());
        return UserResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public int revokeSessions(Long id) {
        return sessionService.revokeAll(getOrThrow(id).getUsername());
    }

    private AppUser getOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь с id=" + id + " не найден"));
    }
}
