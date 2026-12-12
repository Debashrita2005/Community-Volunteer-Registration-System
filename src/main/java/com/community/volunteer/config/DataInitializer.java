package com.community.volunteer.config;

import com.community.volunteer.entity.Role;
import com.community.volunteer.entity.User;
import com.community.volunteer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds the default administrator account on startup if not already present.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:admin@example.com}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Value("${app.admin.name:System Administrator}")
    private String adminName;

    @Override
    public void run(String... args) {
        String normalizedEmail = adminEmail.trim().toLowerCase();
        if (adminPassword == null || adminPassword.isBlank()) {
            log.warn("DEFAULT_ADMIN_PASSWORD is not configured; skipping automatic admin seed.");
            return;
        }
        if (!userRepository.existsByEmail(normalizedEmail)) {
            User admin = User.builder()
                    .name(adminName)
                    .email(normalizedEmail)
                    .password(passwordEncoder.encode(adminPassword))
                    .phone("0000000000")
                    .address("Headquarters")
                    .role(Role.ADMIN)
                    .active(true)
                    .build();
            userRepository.save(admin);
            log.info("Seeded default admin user: {}", normalizedEmail);
        }
    }
}
