package com.community.volunteer.integration;

import com.community.volunteer.dto.CoordinatorEventUpdateDto;
import com.community.volunteer.dto.EventSummaryDto;
import com.community.volunteer.entity.*;
import com.community.volunteer.exception.UnauthorizedAccessException;
import com.community.volunteer.repository.EventRepository;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.CoordinatorService;
import com.community.volunteer.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("h2")
@Transactional
class CoordinatorAttendanceIntegrationTest {

    @Autowired
    private CoordinatorService coordinatorService;

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Test
    void coordinatorSeesOnlyAssignedEventsAndOwnershipIsEnforced() {
        User coord1 = userRepository.findByEmail("coordinator@example.com").orElseThrow();
        User coord2 = userRepository.findByEmail("coordinator2@example.com").orElseThrow();

        List<EventSummaryDto> coord1Events = coordinatorService.getAssignedEvents(coord1.getId());
        assertThat(coord1Events).isNotEmpty();
        assertThat(coord1Events).allSatisfy(e -> assertThat(e.getCoordinatorId()).isEqualTo(coord1.getId()));

        List<EventSummaryDto> coord2Events = coordinatorService.getAssignedEvents(coord2.getId());
        Long coord2EventId = coord2Events.get(0).getId();

        assertThatThrownBy(() -> coordinatorService.getAssignedEventDetail(coord1.getId(), coord2EventId))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    void hoursAreAddedOnlyWhenPresentAndEventCompleted() {
        User coord1 = userRepository.findByEmail("coordinator@example.com").orElseThrow();
        User volunteer2 = userRepository.findByEmail("volunteer2@example.com").orElseThrow();

        Event event = eventRepository.save(Event.builder()
                .name("Community Garden Setup")
                .description("Build raised beds")
                .category(EventCategory.TREE_PLANTATION)
                .date(LocalDate.now())
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(12, 0))
                .location("Community Garden")
                .maxCapacity(15)
                .durationHours(4.0)
                .status(EventStatus.UPCOMING)
                .coordinator(coord1)
                .build());

        Registration reg = registrationRepository.save(Registration.builder()
                .volunteer(volunteer2)
                .event(event)
                .status(RegistrationStatus.APPROVED)
                .build());

        double hoursBefore = registrationService.getVolunteerDashboard(volunteer2.getId()).getTotalHours();

        // Transition to ONGOING and mark present
        CoordinatorEventUpdateDto updateDto = coordinatorService.getEventUpdateForm(coord1.getId(), event.getId());
        updateDto.setStatus(EventStatus.ONGOING);
        coordinatorService.updateAssignedEvent(coord1.getId(), event.getId(), updateDto);

        coordinatorService.markAttendance(coord1.getId(), event.getId(), reg.getId(), true, 4.0);

        // Still ONGOING -> hours must NOT be added to volunteer total yet
        double hoursWhileOngoing = registrationService.getVolunteerDashboard(volunteer2.getId()).getTotalHours();
        assertThat(hoursWhileOngoing).isEqualTo(hoursBefore);

        // Mark event COMPLETED -> hours now count!
        coordinatorService.completeEvent(coord1.getId(), event.getId());
        double hoursAfterComplete = registrationService.getVolunteerDashboard(volunteer2.getId()).getTotalHours();
        assertThat(hoursAfterComplete).isEqualTo(hoursBefore + 4.0);

        // Marking absent resets hours to 0
        coordinatorService.markAttendance(coord1.getId(), event.getId(), reg.getId(), false, 4.0);
        double hoursAfterAbsent = registrationService.getVolunteerDashboard(volunteer2.getId()).getTotalHours();
        assertThat(hoursAfterAbsent).isEqualTo(hoursBefore);
    }
}
