package com.bcet.club.unit;

import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.DuplicateResourceException;
import com.bcet.club.exception.UnauthorizedAccessException;
import com.bcet.club.repository.CertificateRepository;
import com.bcet.club.repository.EventRepository;
import com.bcet.club.repository.RegistrationRepository;
import com.bcet.club.repository.UserRepository;
import com.bcet.club.service.NotificationService;
import com.bcet.club.service.impl.RegistrationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceUnitTest {

    @Mock private RegistrationRepository registrationRepository;
    @Mock private EventRepository eventRepository;
    @Mock private UserRepository userRepository;
    @Mock private CertificateRepository certificateRepository;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private RegistrationServiceImpl registrationService;

    private User student;
    private Event upcomingEvent;

    @BeforeEach
    void setUp() {
        Club club = Club.builder().id(1L).name("Robonixx").code("ROBO").active(true).build();
        student = User.builder().id(10L).name("Rohan").email("rohan@bcetdgp.ac.in").role(Role.STUDENT).build();
        upcomingEvent = Event.builder()
                .id(100L)
                .title("Robotics Workshop")
                .club(club)
                .category(EventCategory.WORKSHOP)
                .dateFrom(LocalDate.now().plusDays(5))
                .dateTo(LocalDate.now().plusDays(5))
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(13, 0))
                .venue("Lab 1")
                .maxCapacity(30)
                .registrationDeadline(LocalDateTime.now().plusDays(4))
                .status(EventStatus.UPCOMING)
                .autoApprove(true)
                .build();
    }

    @Test
    void rejectsRegistrationWhenEventAtCapacity() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(student));
        when(eventRepository.findById(100L)).thenReturn(Optional.of(upcomingEvent));
        when(registrationRepository.findByStudentIdAndEventId(10L, 100L)).thenReturn(Optional.empty());
        when(registrationRepository.countByEventIdAndStatusIn(eq(100L), anyList())).thenReturn(30L);

        assertThatThrownBy(() -> registrationService.registerStudentForEvent(10L, 100L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("maximum capacity");

        verify(registrationRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateActiveRegistration() {
        Registration existing = Registration.builder()
                .id(5L).student(student).event(upcomingEvent).status(RegistrationStatus.PENDING).build();

        when(userRepository.findById(10L)).thenReturn(Optional.of(student));
        when(eventRepository.findById(100L)).thenReturn(Optional.of(upcomingEvent));
        when(registrationRepository.findByStudentIdAndEventId(10L, 100L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> registrationService.registerStudentForEvent(10L, 100L))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void rejectsRegistrationAfterDeadline() {
        upcomingEvent.setRegistrationDeadline(LocalDateTime.now().minusMinutes(5));
        when(userRepository.findById(10L)).thenReturn(Optional.of(student));
        when(eventRepository.findById(100L)).thenReturn(Optional.of(upcomingEvent));

        assertThatThrownBy(() -> registrationService.registerStudentForEvent(10L, 100L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("deadline");
    }

    @Test
    void rejectsCancellingAnotherStudentsRegistration() {
        Registration reg = Registration.builder()
                .id(55L).student(student).event(upcomingEvent).status(RegistrationStatus.APPROVED).build();
        when(registrationRepository.findById(55L)).thenReturn(Optional.of(reg));

        assertThatThrownBy(() -> registrationService.cancelRegistration(999L, 55L))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    void autoApproveSetsApprovedAndSendsNotification() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(student));
        when(eventRepository.findById(100L)).thenReturn(Optional.of(upcomingEvent));
        when(registrationRepository.findByStudentIdAndEventId(10L, 100L)).thenReturn(Optional.empty());
        when(registrationRepository.countByEventIdAndStatusIn(eq(100L), anyList())).thenReturn(5L);
        when(registrationRepository.save(any(Registration.class))).thenAnswer(inv -> inv.getArgument(0));

        Registration saved = registrationService.registerStudentForEvent(10L, 100L);
        assertThat(saved.getStatus()).isEqualTo(RegistrationStatus.APPROVED);
        verify(notificationService).notifyUser(eq(student), contains("confirmed"), eq(NotificationType.REGISTRATION_APPROVED));
    }
}
