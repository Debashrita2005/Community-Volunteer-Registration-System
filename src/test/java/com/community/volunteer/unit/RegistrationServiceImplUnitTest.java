package com.community.volunteer.unit;

import com.community.volunteer.entity.*;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.exception.DuplicateResourceException;
import com.community.volunteer.exception.UnauthorizedAccessException;
import com.community.volunteer.repository.AttendanceRepository;
import com.community.volunteer.repository.EventRepository;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.NotificationService;
import com.community.volunteer.service.impl.RegistrationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceImplUnitTest {

    @Mock
    private RegistrationRepository registrationRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private RegistrationServiceImpl registrationService;

    private User volunteer;
    private Event upcomingEvent;

    @BeforeEach
    void setUp() {
        volunteer = User.builder()
                .id(10L)
                .name("Jordan Lee")
                .email("volunteer@example.com")
                .role(Role.VOLUNTEER)
                .active(true)
                .build();

        upcomingEvent = Event.builder()
                .id(20L)
                .name("Tree Planting")
                .category(EventCategory.TREE_PLANTATION)
                .date(LocalDate.now().plusDays(5))
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(12, 0))
                .location("City Park")
                .maxCapacity(5)
                .status(EventStatus.UPCOMING)
                .durationHours(3.0)
                .build();
    }

    @Test
    void registerForEventSucceedsAndSendsNotification() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(volunteer));
        when(eventRepository.findById(20L)).thenReturn(Optional.of(upcomingEvent));
        when(registrationRepository.findByVolunteerIdAndEventId(10L, 20L)).thenReturn(Optional.empty());
        when(registrationRepository.countByEventIdAndStatusIn(eq(20L), any())).thenReturn(2L);
        when(registrationRepository.save(any(Registration.class))).thenAnswer(inv -> inv.getArgument(0));

        Registration result = registrationService.registerForEvent(10L, 20L);

        assertThat(result.getStatus()).isEqualTo(RegistrationStatus.PENDING);
        verify(registrationRepository).save(any(Registration.class));
        verify(notificationService).notifyUser(eq(volunteer), anyString(), eq(NotificationType.REGISTRATION_SUCCESS), anyString());
    }

    @Test
    void registerForEventThrowsWhenCapacityIsFull() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(volunteer));
        when(eventRepository.findById(20L)).thenReturn(Optional.of(upcomingEvent));
        when(registrationRepository.findByVolunteerIdAndEventId(10L, 20L)).thenReturn(Optional.empty());
        when(registrationRepository.countByEventIdAndStatusIn(eq(20L), any())).thenReturn(5L);

        assertThatThrownBy(() -> registrationService.registerForEvent(10L, 20L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("maximum capacity");

        verify(registrationRepository, never()).save(any());
    }

    @Test
    void registerForEventThrowsOnDuplicateActiveRegistration() {
        Registration existing = Registration.builder()
                .id(1L)
                .volunteer(volunteer)
                .event(upcomingEvent)
                .status(RegistrationStatus.APPROVED)
                .build();

        when(userRepository.findById(10L)).thenReturn(Optional.of(volunteer));
        when(eventRepository.findById(20L)).thenReturn(Optional.of(upcomingEvent));
        when(registrationRepository.findByVolunteerIdAndEventId(10L, 20L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> registrationService.registerForEvent(10L, 20L))
                .isInstanceOf(DuplicateResourceException.class);

        verify(registrationRepository, never()).save(any());
    }

    @Test
    void cancelRegistrationBlocksNonOwner() {
        User otherVolunteer = User.builder().id(99L).role(Role.VOLUNTEER).active(true).build();
        Registration reg = Registration.builder()
                .id(1L)
                .volunteer(otherVolunteer)
                .event(upcomingEvent)
                .status(RegistrationStatus.PENDING)
                .build();

        when(registrationRepository.findById(1L)).thenReturn(Optional.of(reg));

        assertThatThrownBy(() -> registrationService.cancelRegistration(10L, 1L))
                .isInstanceOf(UnauthorizedAccessException.class);
    }
}
