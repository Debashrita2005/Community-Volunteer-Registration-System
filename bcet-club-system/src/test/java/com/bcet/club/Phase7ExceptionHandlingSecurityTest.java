package com.bcet.club;

import com.bcet.club.entity.User;
import com.bcet.club.repository.UserRepository;
import com.bcet.club.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class Phase7ExceptionHandlingSecurityTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private UserService userService;

    @Test
    void resourceNotFoundRendersCustom404Page() throws Exception {
        mockMvc.perform(get("/events/999999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().string(containsString("404 - Page Not Found")));

        mockMvc.perform(get("/clubs/999999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    void errorPagesRenderCleanly() throws Exception {
        mockMvc.perform(get("/error/403")).andExpect(status().isOk()).andExpect(content().string(containsString("403")));
        mockMvc.perform(get("/error/404")).andExpect(status().isOk()).andExpect(content().string(containsString("404")));
        mockMvc.perform(get("/error/500")).andExpect(status().isOk()).andExpect(content().string(containsString("500")));
    }

    @Test
    @WithUserDetails("student1@bcetdgp.ac.in")
    void csrfIsEnforcedOnAuthenticatedPostRequests() throws Exception {
        mockMvc.perform(post("/notifications/read-all"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/notifications/read-all").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notifications"));
    }

    @Test
    void inactiveStudentCannotLogInAndLogoutRedirectsCleanly() throws Exception {
        User admin = userRepository.findByEmail("superadmin@bcetdgp.ac.in").orElseThrow();
        User s2 = userRepository.findByEmail("student2@bcetdgp.ac.in").orElseThrow();

        // Deactivate s2 and confirm login fails
        userService.toggleUserActive(s2.getId(), admin.getId());
        assertThat(userRepository.findById(s2.getId()).orElseThrow().isActive()).isFalse();

        mockMvc.perform(formLogin("/login").user("email", "student2@bcetdgp.ac.in").password("Password@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));

        // Logout flow
        mockMvc.perform(logout("/logout"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout=true"));
    }

    @Test
    void passwordIsBcryptHashedInDatabase() {
        User s1 = userRepository.findByEmail("student1@bcetdgp.ac.in").orElseThrow();
        assertThat(s1.getPassword()).startsWith("$2a$");
    }
}
