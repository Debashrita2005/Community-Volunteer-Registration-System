package com.bcet.club;

import com.bcet.club.dto.*;
import com.bcet.club.entity.*;
import com.bcet.club.exception.UnauthorizedAccessException;
import com.bcet.club.repository.*;
import com.bcet.club.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class Phase6DashboardReportsNotificationsTest {

    @Autowired private NotificationService notificationService;
    @Autowired private DashboardReportService reportService;
    @Autowired private RegistrationService registrationService;
    @Autowired private EventService eventService;
    @Autowired private EventOperationsService operationsService;
    @Autowired private UserService userService;
    @Autowired private ClubRepository clubRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private MockMvc mockMvc;

    @Test
    void notificationsTriggerAcrossLifecycleDeduplicateRemindersAndPreventIdor() {
        User admin = userRepository.findByEmail("superadmin@bcetdgp.ac.in").orElseThrow();
        User s1 = userRepository.findByEmail("student1@bcetdgp.ac.in").orElseThrow();
        User s2 = userRepository.findByEmail("student2@bcetdgp.ac.in").orElseThrow();
        Club robo = clubRepository.findByCodeIgnoreCase("ROBO").orElseThrow();

        // Create an upcoming event scheduled for TOMORROW with manual approval
        EventFormDto tomorrowDto = new EventFormDto();
        tomorrowDto.setTitle("Tomorrow IoT Buildathon");
        tomorrowDto.setDescription("Hands-on ESP32 IoT session.");
        tomorrowDto.setClubId(robo.getId());
        tomorrowDto.setCategory(EventCategory.WORKSHOP);
        tomorrowDto.setDateFrom(LocalDate.now().plusDays(1));
        tomorrowDto.setDateTo(LocalDate.now().plusDays(1));
        tomorrowDto.setStartTime(LocalTime.of(10, 0));
        tomorrowDto.setEndTime(LocalTime.of(15, 0));
        tomorrowDto.setVenue("IoT Lab");
        tomorrowDto.setMaxCapacity(40);
        tomorrowDto.setRegistrationDeadline(LocalDateTime.now().plusHours(12));
        tomorrowDto.setAutoApprove(false);

        Event tomorrowEvent = eventService.createEvent(tomorrowDto, null, admin.getId(), true);

        Registration s2Reg = registrationService.registerStudentForEvent(s2.getId(), tomorrowEvent.getId());
        assertThat(notificationService.getUserNotifications(s2.getId()))
                .anyMatch(n -> n.getType() == NotificationType.REGISTRATION_RECEIVED);

        operationsService.approveRegistration(s2Reg.getId(), admin.getId(), true);
        assertThat(notificationService.getUserNotifications(s2.getId()))
                .anyMatch(n -> n.getType() == NotificationType.REGISTRATION_APPROVED);

        // Reschedule triggers EVENT_RESCHEDULED
        EventFormDto editForm = eventService.getEventFormById(tomorrowEvent.getId(), admin.getId(), true);
        editForm.setVenue("Auditorium Annex");
        eventService.updateEvent(tomorrowEvent.getId(), editForm, null, admin.getId(), true);
        assertThat(notificationService.getUserNotifications(s2.getId()))
                .anyMatch(n -> n.getType() == NotificationType.EVENT_RESCHEDULED);

        // Scheduled 24-hour reminder dispatches once and deduplicates on second run
        int firstRun = notificationService.sendUpcomingEventReminders();
        int secondRun = notificationService.sendUpcomingEventReminders();
        assertThat(firstRun).isGreaterThanOrEqualTo(1);
        assertThat(secondRun).isZero();
        assertThat(notificationService.getUserNotifications(s2.getId()))
                .anyMatch(n -> n.getType() == NotificationType.EVENT_REMINDER);

        // Cancel event triggers EVENT_CANCELLED
        eventService.cancelEvent(tomorrowEvent.getId(), admin.getId(), true);
        assertThat(notificationService.getUserNotifications(s2.getId()))
                .anyMatch(n -> n.getType() == NotificationType.EVENT_CANCELLED);

        // Mark-read & IDOR check
        List<NotificationViewDto> s2Notifs = notificationService.getUserNotifications(s2.getId());
        Long notifId = s2Notifs.get(0).getId();
        assertThatThrownBy(() -> notificationService.markAsRead(notifId, s1.getId()))
                .isInstanceOf(UnauthorizedAccessException.class);

        long unreadBefore = notificationService.countUnread(s2.getId());
        notificationService.markAsRead(notifId, s2.getId());
        assertThat(notificationService.countUnread(s2.getId())).isEqualTo(unreadBefore - 1);

        notificationService.markAllAsRead(s2.getId());
        assertThat(notificationService.countUnread(s2.getId())).isZero();
    }

    @Test
    void analyticsDashboardsReportsCsvAndStudentActivationWork() {
        User admin = userRepository.findByEmail("superadmin@bcetdgp.ac.in").orElseThrow();
        User roboHead = userRepository.findByEmail("robonixx.head@bcetdgp.ac.in").orElseThrow();
        User s2 = userRepository.findByEmail("student2@bcetdgp.ac.in").orElseThrow();

        AdminDashboardDto adminDash = reportService.getAdminDashboard();
        assertThat(adminDash.getTotalClubs()).isGreaterThanOrEqualTo(5);
        assertThat(adminDash.getClubChartLabels()).contains("Robonixx", "GDG on BCET");
        assertThat(adminDash.getDepartmentChartLabels()).isNotEmpty();

        ClubHeadDashboardDto roboDash = reportService.getClubHeadDashboard(roboHead.getId());
        assertThat(roboDash.getManagedClubs()).extracting(Club::getCode).containsExactly("ROBO");
        assertThat(roboDash.getEventRows()).isNotEmpty();

        assertThat(reportService.exportClubReportCsv()).contains("Club Name,Code,Status");
        assertThat(reportService.exportEventReportCsv()).contains("Event Title,Club,Date");
        assertThat(reportService.exportStudentReportCsv()).contains("Student Name,Roll Number");

        User toggled = userService.toggleUserActive(s2.getId(), admin.getId());
        assertThat(toggled.isActive()).isFalse();
        User reactivated = userService.toggleUserActive(s2.getId(), admin.getId());
        assertThat(reactivated.isActive()).isTrue();
    }

    @Test
    @WithUserDetails("superadmin@bcetdgp.ac.in")
    void superAdminDashboardReportsAndStudentEndpointsRender() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BCET Campus Analytics Dashboard")));

        mockMvc.perform(get("/admin/reports"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Club-wise Participation")));

        mockMvc.perform(get("/admin/reports/clubs.csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));

        mockMvc.perform(get("/admin/reports/events.csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));

        mockMvc.perform(get("/admin/reports/students.csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));

        mockMvc.perform(get("/admin/students"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Registered BCET Students")));
    }

    @Test
    @WithUserDetails("robonixx.head@bcetdgp.ac.in")
    void clubHeadDashboardRendersAndBlocksAdminReports() throws Exception {
        mockMvc.perform(get("/club-head/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Robonixx")));

        mockMvc.perform(get("/admin/reports"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("student1@bcetdgp.ac.in")
    void studentNotificationsPageRenders() throws Exception {
        mockMvc.perform(get("/notifications"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Notifications")));
    }
}
