package com.community.volunteer.integration;

import com.community.volunteer.dto.AdminDashboardDto;
import com.community.volunteer.dto.CoordinatorCreateRequest;
import com.community.volunteer.entity.RegistrationStatus;
import com.community.volunteer.entity.Role;
import com.community.volunteer.entity.User;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.AdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class AdminDashboardReportsIntegrationTest {

    @Autowired
    private AdminService adminService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void adminDashboardStatsAndCsvReportsWork() {
        AdminDashboardDto stats = adminService.getDashboardStats();
        assertThat(stats.getTotalVolunteers()).isGreaterThanOrEqualTo(2);
        assertThat(stats.getTotalEvents()).isGreaterThanOrEqualTo(4);
        assertThat(stats.getTotalHoursLogged()).isEqualTo(3.0);
        assertThat(stats.getCategoryLabels()).hasSize(5);
        assertThat(stats.getMonthlyLabels()).hasSize(6);

        String volCsv = adminService.exportVolunteerReportCsv();
        assertThat(volCsv).contains("Volunteer ID,Name,Email");
        assertThat(volCsv).contains("volunteer1@example.com");

        String eventCsv = adminService.exportEventReportCsv();
        assertThat(eventCsv).contains("Event ID,Name,Category");
        assertThat(eventCsv).contains("Beach & Boardwalk Cleanliness Initiative");
    }

    @Test
    void adminCanManageCoordinatorsUsersAndRegistrations() {
        User admin = userRepository.findByEmail("admin@example.com").orElseThrow();
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();

        // Cannot deactivate self
        assertThatThrownBy(() -> adminService.toggleUserActive(admin.getId(), admin.getId()))
                .isInstanceOf(BusinessException.class);

        // Toggle volunteer active state
        adminService.toggleUserActive(v1.getId(), admin.getId());
        assertThat(userRepository.findById(v1.getId()).orElseThrow().isActive()).isFalse();

        // Create new coordinator
        CoordinatorCreateRequest req = new CoordinatorCreateRequest();
        req.setName("Sam Coordinator");
        req.setEmail("sam.coord@example.com");
        req.setPhone("555-8888");
        req.setAddress("99 Center St");
        req.setPassword("Coord@123");
        User coord = adminService.createCoordinator(req);
        assertThat(coord.getRole()).isEqualTo(Role.COORDINATOR);

        // Approve a pending registration
        Long pendingId = registrationRepository.findByStatusOrderByRegisteredAtDesc(RegistrationStatus.PENDING)
                .get(0).getId();
        adminService.approveRegistration(pendingId);
        assertThat(registrationRepository.findById(pendingId).orElseThrow().getStatus())
                .isEqualTo(RegistrationStatus.APPROVED);
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void adminEndpointsRenderAndDownloadCsv() throws Exception {
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/users")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/registrations")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/reports")).andExpect(status().isOk());

        mockMvc.perform(get("/admin/reports/volunteers.csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"volunteer-participation-report.csv\""));

        mockMvc.perform(get("/admin/reports/events.csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"event-wise-report.csv\""));
    }
}
