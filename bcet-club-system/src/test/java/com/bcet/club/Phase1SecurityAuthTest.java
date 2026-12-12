package com.bcet.club;

import com.bcet.club.dto.ResetPasswordRequest;
import com.bcet.club.dto.StudentRegisterRequest;
import com.bcet.club.entity.Department;
import com.bcet.club.entity.Role;
import com.bcet.club.entity.User;
import com.bcet.club.exception.DuplicateResourceException;
import com.bcet.club.repository.ClubRepository;
import com.bcet.club.repository.UserRepository;
import com.bcet.club.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class Phase1SecurityAuthTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private ClubRepository clubRepository;
    @Autowired private UserService userService;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void superAdminAndFiveBcetClubsSeededOnStartup() {
        User superAdmin = userRepository.findByEmail("superadmin@bcetdgp.ac.in").orElse(null);
        assertThat(superAdmin).isNotNull();
        assertThat(superAdmin.getRole()).isEqualTo(Role.SUPER_ADMIN);
        assertThat(passwordEncoder.matches("Admin@123", superAdmin.getPassword())).isTrue();

        assertThat(clubRepository.count()).isEqualTo(5);
        assertThat(clubRepository.findByCodeIgnoreCase("ROBO")).isPresent();
        assertThat(clubRepository.findByCodeIgnoreCase("GDG")).isPresent();
        assertThat(clubRepository.findByCodeIgnoreCase("CYBER")).isPresent();
        assertThat(clubRepository.findByCodeIgnoreCase("CODE")).isPresent();
        assertThat(clubRepository.findByCodeIgnoreCase("NSS")).isPresent();
    }

    @Test
    void studentRegistrationEnforcesUniqueEmailAndRollNumber() {
        StudentRegisterRequest req = new StudentRegisterRequest();
        req.setName("Sayan Ghosh");
        req.setEmail("sayan.ghosh@bcetdgp.ac.in");
        req.setPhone("9800055501");
        req.setRollNumber("BCET-CSE-25-077");
        req.setDepartment(Department.CSE);
        req.setYear(1);
        req.setSection("A");
        req.setPassword("Secret@123");
        req.setConfirmPassword("Secret@123");

        User saved = userService.registerStudent(req);
        assertThat(saved.getRole()).isEqualTo(Role.STUDENT);
        assertThat(passwordEncoder.matches("Secret@123", saved.getPassword())).isTrue();

        // Duplicate email blocked
        assertThatThrownBy(() -> userService.registerStudent(req))
                .isInstanceOf(DuplicateResourceException.class);

        // Duplicate roll number blocked
        StudentRegisterRequest dupRoll = new StudentRegisterRequest();
        dupRoll.setName("Other Student");
        dupRoll.setEmail("other.student@bcetdgp.ac.in");
        dupRoll.setPhone("9800055502");
        dupRoll.setRollNumber("BCET-CSE-25-077");
        dupRoll.setDepartment(Department.CSE);
        dupRoll.setYear(1);
        dupRoll.setPassword("Secret@123");
        dupRoll.setConfirmPassword("Secret@123");

        assertThatThrownBy(() -> userService.registerStudent(dupRoll))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void forgotAndResetPasswordTokenFlowWorks() {
        String token = userService.createPasswordResetToken("student1@bcetdgp.ac.in");
        assertThat(token).isNotBlank();

        ResetPasswordRequest resetReq = new ResetPasswordRequest();
        resetReq.setToken(token);
        resetReq.setNewPassword("NewPass@123");
        resetReq.setConfirmPassword("NewPass@123");
        userService.resetPassword(resetReq);

        User updated = userRepository.findByEmail("student1@bcetdgp.ac.in").orElseThrow();
        assertThat(passwordEncoder.matches("NewPass@123", updated.getPassword())).isTrue();
    }

    @Test
    void roleBasedRoutesAreProtected() throws Exception {
        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "student1@bcetdgp.ac.in", roles = "STUDENT")
    void studentGetsForbiddenOnAdminAndClubHeadRoutes() throws Exception {
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/club-head/dashboard")).andExpect(status().isForbidden());
    }
}
