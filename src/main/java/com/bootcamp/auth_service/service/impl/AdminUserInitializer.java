package com.bootcamp.auth_service.service.impl;

import com.bootcamp.auth_service.config.AdminProperties;
import com.bootcamp.auth_service.model.enums.Role;
import com.bootcamp.auth_service.model.document.User;
import com.bootcamp.auth_service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminUserInitializer implements ApplicationRunner {

    private final AdminProperties adminProperties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        String username = adminProperties.username();
        String password = adminProperties.password();
        if (isBlank(username) || isBlank(password)) {
            log.warn("ADMIN_USERNAME or ADMIN_PASSWORD is not set: the admin user was not created");
            return;
        }
        boolean exists = userRepository.existsByUsername(username).blockingGet();
        if (exists) {
            log.info("Admin user {} already exists", username);
            return;
        }
        User admin = User.builder()
                .username(username)
                .password(passwordEncoder.encode(password))
                .role(Role.ADMIN)
                .build();
        userRepository.save(admin).blockingGet();
        log.info("Admin user {} created", username);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
