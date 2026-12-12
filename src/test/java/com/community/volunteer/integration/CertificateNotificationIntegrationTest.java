package com.community.volunteer.integration;

import com.community.volunteer.dto.CertificateViewDto;
import com.community.volunteer.dto.EventFormDto;
import com.community.volunteer.entity.*;
import com.community.volunteer.exception.UnauthorizedAccessException;
import com.community.volunteer.repository.EventRepository;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class CertificateNotificationIntegrationTest {

    @Autowired
    private CertificateService certificateService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private AdminService adminService;

    @Autowired
    private EventService eventService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void certificateAutoIssuedPdfGeneratedAndOwnershipEnforced() {
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();
        User v2 = userRepository.findByEmail("volunteer2@example.com").orElseThrow();

        List<CertificateViewDto> certs = certificateService.getVolunteerCertificates(v1.getId());
        assertThat(certs).hasSize(1);
        CertificateViewDto cert = certs.get(0);
        assertThat(cert.getCertificateNumber()).startsWith("CERT-");
        assertThat(cert.getHours()).isEqualTo(3.0);

        byte[] pdfBytes = certificateService.generateCertificatePdf(v1.getId(), cert.getId());
        String header = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
        assertThat(header).isEqualTo("%PDF-");

        // Another volunteer cannot access or download v1's certificate
        assertThatThrownBy(() -> certificateService.generateCertificatePdf(v2.getId(), cert.getId()))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    void notificationsCreatedAcrossLifecycleAndRemindersDeduplicated() {
        User v2 = userRepository.findByEmail("volunteer2@example.com").orElseThrow();

        // Create an event for tomorrow
        EventFormDto dto = new EventFormDto();
        dto.setName("Tomorrow Park Cleanliness");
        dto.setDescription("Morning park cleanup");
        dto.setCategory(EventCategory.CLEANLINESS);
        dto.setDate(LocalDate.now().plusDays(1));
        dto.setStartTime(LocalTime.of(9, 0));
        dto.setEndTime(LocalTime.of(12, 0));
        dto.setLocation("Green Park");
        dto.setMaxCapacity(20);
        dto.setDurationHours(3.0);
        dto.setStatus(EventStatus.UPCOMING);
        Event tomorrowEvent = eventService.createEvent(dto);

        // Register -> REGISTRATION_SUCCESS
        Registration reg = registrationService.registerForEvent(v2.getId(), tomorrowEvent.getId());
        assertThat(notificationService.getUnreadCount(v2.getId())).isEqualTo(1);

        // Approve -> REGISTRATION_APPROVED
        adminService.approveRegistration(reg.getId());
        assertThat(notificationService.getUnreadCount(v2.getId())).isEqualTo(2);

        // Reminder scheduler -> EVENT_REMINDER
        int sentFirst = notificationService.sendUpcomingEventReminders();
        assertThat(sentFirst).isEqualTo(1);
        assertThat(notificationService.getUnreadCount(v2.getId())).isEqualTo(3);

        // Second reminder run does not duplicate
        int sentSecond = notificationService.sendUpcomingEventReminders();
        assertThat(sentSecond).isEqualTo(0);

        // Cancel event -> EVENT_CANCELLED
        eventService.cancelEvent(tomorrowEvent.getId());
        assertThat(notificationService.getUnreadCount(v2.getId())).isEqualTo(4);

        // Mark all as read
        notificationService.markAllAsRead(v2.getId());
        assertThat(notificationService.getUnreadCount(v2.getId())).isEqualTo(0);
    }

    @Test
    @WithUserDetails("volunteer1@example.com")
    void volunteerCertificatesAndNotificationsEndpointsWork() throws Exception {
        mockMvc.perform(get("/volunteer/certificates"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/notifications"))
                .andExpect(status().isOk());

        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();
        Long certId = certificateService.getVolunteerCertificates(v1.getId()).get(0).getId();

        mockMvc.perform(get("/volunteer/certificates/" + certId))
                .andExpect(status().isOk());

        mockMvc.perform(get("/volunteer/certificates/" + certId + "/download"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"));
    }
}
