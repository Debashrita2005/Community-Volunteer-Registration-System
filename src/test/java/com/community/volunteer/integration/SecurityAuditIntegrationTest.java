package com.community.volunteer.integration;

import com.community.volunteer.entity.Event;
import com.community.volunteer.entity.Registration;
import com.community.volunteer.entity.RegistrationStatus;
import com.community.volunteer.entity.User;
import com.community.volunteer.repository.EventRepository;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.CertificateService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Step 4 QA security audit tests covering BCrypt hashing, RBAC, IDOR, CSRF, logout, and inactive users.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class SecurityAuditIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private CertificateService certificateService;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void passwordsAreBCryptHashedInDatabase() {
        User admin = userRepository.findByEmail("admin@example.com").orElseThrow();
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();

        assertThat(admin.getPassword()).startsWith("$2");
        assertThat(admin.getPassword()).isNotEqualTo("Admin@123");
        assertThat(passwordEncoder.matches("Admin@123", admin.getPassword())).isTrue();

        assertThat(v1.getPassword()).startsWith("$2");
        assertThat(v1.getPassword()).isNotEqualTo("Password@123");
        assertThat(passwordEncoder.matches("Password@123", v1.getPassword())).isTrue();
    }

    @Test
    @WithUserDetails("volunteer1@example.com")
    void volunteerCannotAccessAdminRoutesOrOtherVolunteersData_idorCheck() throws Exception {
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/users")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/reports")).andExpect(status().isForbidden());

        // Create a certificate owned by volunteer1, then try accessing it as volunteer2 via IDOR
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();
        Long v1CertId = certificateService.getVolunteerCertificates(v1.getId()).get(0).getId();
        assertThat(v1CertId).isNotNull();

        // Also grab a registration owned by volunteer2 and verify volunteer1 cannot cancel it (403)
        User v2 = userRepository.findByEmail("volunteer2@example.com").orElseThrow();
        Registration v2Reg = registrationRepository.findByVolunteerIdOrderByRegisteredAtDesc(v2.getId()).get(0);

        mockMvc.perform(post("/volunteer/registrations/" + v2Reg.getId() + "/cancel").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("volunteer2@example.com")
    void volunteerCannotDownloadAnotherVolunteersCertificateById() throws Exception {
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();
        Long v1CertId = certificateService.getVolunteerCertificates(v1.getId()).get(0).getId();

        mockMvc.perform(get("/volunteer/certificates/" + v1CertId))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/volunteer/certificates/" + v1CertId + "/download"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("coordinator@example.com")
    void coordinatorCannotAccessAnotherCoordinatorsEvent() throws Exception {
        User coord2 = userRepository.findByEmail("coordinator2@example.com").orElseThrow();
        Event coord2Event = eventRepository.findByCoordinatorIdOrderByDateAscStartTimeAsc(coord2.getId()).get(0);

        mockMvc.perform(get("/coordinator/events/" + coord2Event.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("volunteer1@example.com")
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/profile/update")
                        .param("name", "Hacker")
                        .param("phone", "555-0000")
                        .param("address", "Nowhere"))
                .andExpect(status().isForbidden());
    }

    @Test
    void inactiveUserCannotLoginAndLogoutInvalidatesSession() throws Exception {
        // Active user login + logout check
        MvcResult loginResult = mockMvc.perform(formLogin("/login")
                        .user("email", "volunteer1@example.com")
                        .password("Password@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/volunteer/dashboard"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession();
        mockMvc.perform(post("/logout").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout=true"));

        mockMvc.perform(get("/volunteer/dashboard").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        // Deactivate volunteer2 -> login must fail
        User v2 = userRepository.findByEmail("volunteer2@example.com").orElseThrow();
        v2.setActive(false);
        userRepository.saveAndFlush(v2);

        mockMvc.perform(formLogin("/login")
                        .user("email", "volunteer2@example.com")
                        .password("Password@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));
    }
}
