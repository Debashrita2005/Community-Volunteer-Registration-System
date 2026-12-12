package com.community.volunteer.integration;

import com.community.volunteer.dto.EventFormDto;
import com.community.volunteer.entity.*;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.exception.DuplicateResourceException;
import com.community.volunteer.repository.*;
import com.community.volunteer.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Step 3 QA verification of all 8 core domain business rules.
 */
@SpringBootTest
@ActiveProfiles("h2")
@Transactional
class BusinessRulesIntegrationTest {

    @Autowired private RegistrationService registrationService;
    @Autowired private EventService eventService;
    @Autowired private AdminService adminService;
    @Autowired private CoordinatorService coordinatorService;
    @Autowired private CertificateService certificateService;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private CertificateRepository certificateRepository;

    private Event createUpcomingEvent(String name, int capacity, User coordinator) {
        EventFormDto dto = new EventFormDto();
        dto.setName(name);
        dto.setDescription("QA test event");
        dto.setCategory(EventCategory.CLEANLINESS);
        dto.setDate(LocalDate.now().plusDays(10));
        dto.setStartTime(LocalTime.of(9, 0));
        dto.setEndTime(LocalTime.of(13, 0));
        dto.setLocation("QA Park");
        dto.setMaxCapacity(capacity);
        dto.setDurationHours(4.0);
        dto.setStatus(EventStatus.UPCOMING);
        dto.setCoordinatorId(coordinator != null ? coordinator.getId() : null);
        return eventService.createEvent(dto);
    }

    @Test
    void rule1_registeringForFullEventIsRejected() {
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();
        User v2 = userRepository.findByEmail("volunteer2@example.com").orElseThrow();
        Event fullEvent = createUpcomingEvent("Cap 1 Event", 1, null);

        registrationService.registerForEvent(v1.getId(), fullEvent.getId());

        assertThatThrownBy(() -> registrationService.registerForEvent(v2.getId(), fullEvent.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("maximum capacity");
    }

    @Test
    void rule2_duplicateRegistrationIsRejected() {
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();
        Event event = createUpcomingEvent("Dup Check Event", 5, null);

        registrationService.registerForEvent(v1.getId(), event.getId());

        assertThatThrownBy(() -> registrationService.registerForEvent(v1.getId(), event.getId()))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void rule3_registeringForPastOrCancelledEventIsRejected() {
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();

        Event pastEvent = eventRepository.save(Event.builder()
                .name("Yesterday Event")
                .description("Past")
                .category(EventCategory.OTHER)
                .date(LocalDate.now().minusDays(1))
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(11, 0))
                .location("Old Site")
                .maxCapacity(10)
                .durationHours(2.0)
                .status(EventStatus.UPCOMING)
                .build());

        assertThatThrownBy(() -> registrationService.registerForEvent(v1.getId(), pastEvent.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("past event");

        Event cancelledEvent = createUpcomingEvent("Cancelled Event", 10, null);
        eventService.cancelEvent(cancelledEvent.getId());

        assertThatThrownBy(() -> registrationService.registerForEvent(v1.getId(), cancelledEvent.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("upcoming events");
    }

    @Test
    void rule4_cancellingAfterEventDateIsRejected() {
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();
        Event pastEvent = eventRepository.save(Event.builder()
                .name("Started Event")
                .description("Already started")
                .category(EventCategory.OTHER)
                .date(LocalDate.now().minusDays(1))
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(12, 0))
                .location("Hall")
                .maxCapacity(10)
                .durationHours(3.0)
                .status(EventStatus.UPCOMING)
                .build());

        Registration reg = registrationRepository.save(Registration.builder()
                .volunteer(v1)
                .event(pastEvent)
                .status(RegistrationStatus.APPROVED)
                .build());

        assertThatThrownBy(() -> registrationService.cancelRegistration(v1.getId(), reg.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("before the event starts");
    }

    @Test
    void rule5And6_hoursAndCertificateRequirePresentAndCompletedEvent() {
        User coord = userRepository.findByEmail("coordinator@example.com").orElseThrow();
        User v2 = userRepository.findByEmail("volunteer2@example.com").orElseThrow();

        Event event = eventRepository.save(Event.builder()
                .name("Cert & Hours Event")
                .description("Verification")
                .category(EventCategory.FOOD_DISTRIBUTION)
                .date(LocalDate.now())
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(12, 0))
                .location("Center")
                .maxCapacity(10)
                .durationHours(4.0)
                .status(EventStatus.ONGOING)
                .coordinator(coord)
                .build());

        Registration reg = registrationRepository.save(Registration.builder()
                .volunteer(v2)
                .event(event)
                .status(RegistrationStatus.APPROVED)
                .build());

        double initialHours = registrationService.getVolunteerDashboard(v2.getId()).getTotalHours();

        // Present while ONGOING -> hours NOT counted, certificate NOT issued
        coordinatorService.markAttendance(coord.getId(), event.getId(), reg.getId(), true, 4.0);
        assertThat(registrationService.getVolunteerDashboard(v2.getId()).getTotalHours()).isEqualTo(initialHours);
        assertThat(certificateRepository.existsByVolunteerIdAndEventId(v2.getId(), event.getId())).isFalse();

        // Mark absent and complete -> hours NOT counted, certificate NOT issued
        coordinatorService.markAttendance(coord.getId(), event.getId(), reg.getId(), false, 4.0);
        coordinatorService.completeEvent(coord.getId(), event.getId());
        assertThat(registrationService.getVolunteerDashboard(v2.getId()).getTotalHours()).isEqualTo(initialHours);
        assertThat(certificateRepository.existsByVolunteerIdAndEventId(v2.getId(), event.getId())).isFalse();

        // Correct to present on COMPLETED event -> hours added AND certificate issued
        coordinatorService.markAttendance(coord.getId(), event.getId(), reg.getId(), true, 4.0);
        assertThat(registrationService.getVolunteerDashboard(v2.getId()).getTotalHours()).isEqualTo(initialHours + 4.0);
        assertThat(certificateRepository.existsByVolunteerIdAndEventId(v2.getId(), event.getId())).isTrue();
    }

    @Test
    void rule7_capacityCountsOnlyPendingAndApprovedRegistrations() {
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();
        User v2 = userRepository.findByEmail("volunteer2@example.com").orElseThrow();
        Event event = createUpcomingEvent("Capacity Slot Test", 2, null);

        Registration r1 = registrationService.registerForEvent(v1.getId(), event.getId()); // PENDING
        Registration r2 = registrationService.registerForEvent(v2.getId(), event.getId()); // PENDING
        assertThat(eventService.getEventSummary(event.getId()).getAvailableSlots()).isEqualTo(0);

        // Reject r1 and cancel r2 -> neither counts toward capacity
        adminService.rejectRegistration(r1.getId());
        registrationService.cancelRegistration(v2.getId(), r2.getId());

        assertThat(eventService.getEventSummary(event.getId()).getAvailableSlots()).isEqualTo(2);
    }

    @Test
    void rule8_deletingEventWithRegistrationsIsBlocked() {
        User v1 = userRepository.findByEmail("volunteer1@example.com").orElseThrow();
        Event event = createUpcomingEvent("No Delete Event", 10, null);
        registrationService.registerForEvent(v1.getId(), event.getId());

        assertThatThrownBy(() -> eventService.deleteEvent(event.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Cancel it instead");
    }
}
