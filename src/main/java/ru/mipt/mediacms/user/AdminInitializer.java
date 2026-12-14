package ru.mipt.mediacms.user;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.mipt.mediacms.config.AppProperties;
import ru.mipt.mediacms.security.Role;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String username = properties.admin().username();
        if (userRepository.existsByUsername(username)) {
            return;
        }
        String hash = passwordEncoder.encode(properties.admin().password());
        userRepository.save(new AppUser(username, hash, Role.ADMIN));
        log.info("Created initial administrator '{}'", username);
    }
}
