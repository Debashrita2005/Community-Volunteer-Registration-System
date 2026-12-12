package com.community.volunteer.integration;

import com.community.volunteer.dto.RegisterRequest;
import com.community.volunteer.entity.Role;
import com.community.volunteer.entity.User;
import com.community.volunteer.exception.DuplicateResourceException;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class SecurityAuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void defaultAdminAndSeedDataExist() {
        User admin = userRepository.findByEmail("admin@example.com").orElse(null);
        assertThat(admin).isNotNull();
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(passwordEncoder.matches("Admin@123", admin.getPassword())).isTrue();

        User volunteer = userRepository.findByEmail("volunteer1@example.com").orElse(null);
        assertThat(volunteer).isNotNull();
        assertThat(volunteer.getRole()).isEqualTo(Role.VOLUNTEER);
        assertThat(passwordEncoder.matches("Password@123", volunteer.getPassword())).isTrue();
    }

    @Test
    void registerVolunteerSuccessAndBlocksDuplicateEmail() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Test Volunteer");
        req.setEmail("new.volunteer@example.com");
        req.setPhone("555-9900");
        req.setAddress("12 Pine Street");
        req.setPassword("Secret@123");
        req.setConfirmPassword("Secret@123");

        User saved = userService.registerVolunteer(req);
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getRole()).isEqualTo(Role.VOLUNTEER);
        assertThat(passwordEncoder.matches("Secret@123", saved.getPassword())).isTrue();

        assertThatThrownBy(() -> userService.registerVolunteer(req))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void unauthenticatedUserIsRedirectedToLoginForProtectedRoutes() throws Exception {
        mockMvc.perform(get("/volunteer/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "volunteer1@example.com", roles = "VOLUNTEER")
    void volunteerCannotAccessAdminOrCoordinatorRoutes() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/coordinator/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void adminCannotAccessVolunteerOnlyRoutes() throws Exception {
        mockMvc.perform(get("/volunteer/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anyUserCanCreateAccountViaRegisterAndThenLogin() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("name", "Anyone User")
                        .param("email", "anyone.user@example.com")
                        .param("phone", "555-1234567")
                        .param("address", "10 Main Road")
                        .param("password", "MyPass@123")
                        .param("confirmPassword", "MyPass@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        MvcResult loginResult = mockMvc.perform(formLogin("/login")
                        .user("email", "anyone.user@example.com")
                        .password("MyPass@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/volunteer/dashboard"))
                .andReturn();

        mockMvc.perform(get("/volunteer/dashboard")
                        .session((org.springframework.mock.web.MockHttpSession) loginResult.getRequest().getSession()))
                .andExpect(status().isOk());
    }
}
