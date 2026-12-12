package com.community.volunteer.integration;

import com.community.volunteer.dto.EventFormDto;
import com.community.volunteer.dto.VolunteerDashboardDto;
import com.community.volunteer.entity.*;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.exception.DuplicateResourceException;
import com.community.volunteer.exception.UnauthorizedAccessException;
import com.community.volunteer.repository.EventRepository;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.EventService;
import com.community.volunteer.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("h2")
@Transactional
class RegistrationDashboardIntegrationTest {

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private EventService eventService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Test
    void registerDuplicateFullPastAndOwnershipRules() {
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();
        User v2 = userRepository.findByEmail("volunteer2@example.com").orElseThrow();

        // Create capacity-1 upcoming event
        EventFormDto dto = new EventFormDto();
        dto.setName("Single Slot Event");
        dto.setDescription("Small team task");
        dto.setCategory(EventCategory.OTHER);
        dto.setDate(LocalDate.now().plusDays(5));
        dto.setStartTime(LocalTime.of(10, 0));
        dto.setEndTime(LocalTime.of(12, 0));
        dto.setLocation("Town Square");
        dto.setMaxCapacity(1);
        dto.setDurationHours(2.0);
        dto.setStatus(EventStatus.UPCOMING);
        Event event = eventService.createEvent(dto);

        Registration reg = registrationService.registerForEvent(v1.getId(), event.getId());
        assertThat(reg.getStatus()).isEqualTo(RegistrationStatus.PENDING);

        // Duplicate blocked
        assertThatThrownBy(() -> registrationService.registerForEvent(v1.getId(), event.getId()))
                .isInstanceOf(DuplicateResourceException.class);

        // Full capacity blocked for v2
        assertThatThrownBy(() -> registrationService.registerForEvent(v2.getId(), event.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("maximum capacity");

        // Another volunteer cannot cancel v1's registration
        assertThatThrownBy(() -> registrationService.cancelRegistration(v2.getId(), reg.getId()))
                .isInstanceOf(UnauthorizedAccessException.class);

        // v1 cancels -> slot frees up for v2
        registrationService.cancelRegistration(v1.getId(), reg.getId());
        Registration reg2 = registrationService.registerForEvent(v2.getId(), event.getId());
        assertThat(reg2.getStatus()).isEqualTo(RegistrationStatus.PENDING);

        // Past event blocked
        Event pastEvent = eventRepository.save(Event.builder()
                .name("Past Event")
                .description("Already happened")
                .category(EventCategory.OTHER)
                .date(LocalDate.now().minusDays(2))
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(11, 0))
                .location("Old Hall")
                .maxCapacity(10)
                .durationHours(2.0)
                .status(EventStatus.UPCOMING)
                .build());

        assertThatThrownBy(() -> registrationService.registerForEvent(v1.getId(), pastEvent.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("past event");
    }

    @Test
    void volunteerDashboardCalculatesCompletedHoursAndLists() {
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();
        VolunteerDashboardDto dashboard = registrationService.getVolunteerDashboard(v1.getId());

        assertThat(dashboard.getTotalHours()).isEqualTo(3.0);
        assertThat(dashboard.getUpcomingRegistrations()).isNotEmpty();
        assertThat(dashboard.getCompletedOrPastRegistrations()).isNotEmpty();
        assertThat(dashboard.getAttendanceRecords()).hasSize(1);
    }
}
