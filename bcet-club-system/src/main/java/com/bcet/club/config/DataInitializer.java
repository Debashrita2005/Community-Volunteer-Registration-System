package com.bcet.club.config;

import com.bcet.club.entity.*;
import com.bcet.club.repository.CertificateConfigRepository;
import com.bcet.club.repository.ClubRepository;
import com.bcet.club.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Seeds default Super Admin, the 5 official BCET clubs, and default certificate settings on startup.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ClubRepository clubRepository;
    private final CertificateConfigRepository certificateConfigRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:superadmin@bcetdgp.ac.in}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Value("${app.admin.name:BCET Super Admin}")
    private String adminName;

    @Override
    @Transactional
    public void run(String... args) {
        seedSuperAdmin();
        seedDefaultClubs();
        seedDefaultCertificateConfig();
    }

    private void seedSuperAdmin() {
        if (adminPassword == null || adminPassword.isBlank()) {
            log.warn("DEFAULT_ADMIN_PASSWORD is not configured; skipping automatic Super Admin seed.");
            return;
        }
        String normalized = adminEmail.trim().toLowerCase();
        if (!userRepository.existsByEmail(normalized)) {
            User superAdmin = User.builder()
                    .name(adminName)
                    .email(normalized)
                    .password(passwordEncoder.encode(adminPassword))
                    .phone("0343-2533186")
                    .rollNumber("BCET-ADMIN-001")
                    .department(Department.OTHER)
                    .role(Role.SUPER_ADMIN)
                    .active(true)
                    .build();
            userRepository.save(superAdmin);
            log.info("Seeded default Super Admin: {}", normalized);
        }
    }

    private void seedDefaultClubs() {
        List<Club> defaultClubs = List.of(
                Club.builder()
                        .name("Robonixx")
                        .code("ROBO")
                        .description("BCET's robotics and embedded systems club building autonomous bots, IoT prototypes, and hardware innovations.")
                        .logoPath("/images/clubs/robonixx.png")
                        .contactEmail("robonixx@bcetdgp.ac.in")
                        .active(true)
                        .build(),
                Club.builder()
                        .name("GDG on BCET")
                        .code("GDG")
                        .description("Google Developer Groups on Campus at BCET focusing on Cloud, Android, Web, Flutter, and AI study jams.")
                        .logoPath("/images/clubs/gdg.png")
                        .contactEmail("gdg@bcetdgp.ac.in")
                        .active(true)
                        .build(),
                Club.builder()
                        .name("Cyber Cell")
                        .code("CYBER")
                        .description("Cybersecurity, ethical hacking, CTF training, and digital safety awareness society of BCET.")
                        .logoPath("/images/clubs/cyber-cell.png")
                        .contactEmail("cybercell@bcetdgp.ac.in")
                        .active(true)
                        .build(),
                Club.builder()
                        .name("Code Vision")
                        .code("CODE")
                        .description("Competitive programming, DSA mentorship, and hackathon preparation community at BCET.")
                        .logoPath("/images/clubs/code-vision.jpg")
                        .contactEmail("codevision@bcetdgp.ac.in")
                        .active(true)
                        .build(),
                Club.builder()
                        .name("NSS")
                        .code("NSS")
                        .description("National Service Scheme BCET unit dedicated to community service, blood donation, and social outreach.")
                        .logoPath("/images/clubs/nss.png")
                        .contactEmail("nss@bcetdgp.ac.in")
                        .active(true)
                        .build()
        );

        for (Club club : defaultClubs) {
            if (!clubRepository.existsByCodeIgnoreCase(club.getCode())
                    && !clubRepository.existsByNameIgnoreCase(club.getName())) {
                clubRepository.save(club);
                log.info("Seeded BCET club: {}", club.getName());
            }
        }
    }

    private void seedDefaultCertificateConfig() {
        if (certificateConfigRepository.count() == 0) {
            CertificateConfig config = CertificateConfig.builder()
                    .collegeName("Bengal College of Engineering and Technology (BCET), Durgapur")
                    .principalName("Dr. S. K. Roy")
                    .principalTitle("Principal, BCET Durgapur")
                    .coordinatorName("Prof. A. Banerjee")
                    .coordinatorTitle("Faculty Activity Coordinator")
                    .build();
            certificateConfigRepository.save(config);
        }
    }
}
