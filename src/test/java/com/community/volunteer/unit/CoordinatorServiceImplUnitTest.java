package com.community.volunteer.unit;

import com.community.volunteer.entity.*;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.exception.UnauthorizedAccessException;
import com.community.volunteer.repository.AttendanceRepository;
import com.community.volunteer.repository.EventRepository;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.CertificateService;
import com.community.volunteer.service.impl.CoordinatorServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CoordinatorServiceImplUnitTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private RegistrationRepository registrationRepository;

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CertificateService certificateService;

    @InjectMocks
    private CoordinatorServiceImpl coordinatorService;

    private User coordinator;
    private User otherCoordinator;
    private Event completedEvent;
    private Registration approvedReg;

    @BeforeEach
    void setUp() {
        coordinator = User.builder().id(1L).name("Coord One").role(Role.COORDINATOR).active(true).build();
        otherCoordinator = User.builder().id(2L).name("Coord Two").role(Role.COORDINATOR).active(true).build();
        User volunteer = User.builder().id(10L).name("Volunteer").role(Role.VOLUNTEER).active(true).build();

        completedEvent = Event.builder()
                .id(100L)
                .name("Food Drive")
                .date(LocalDate.now())
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(13, 0))
                .location("Hub")
                .maxCapacity(20)
                .durationHours(4.0)
                .status(EventStatus.COMPLETED)
                .coordinator(coordinator)
                .build();

        approvedReg = Registration.builder()
                .id(200L)
                .volunteer(volunteer)
                .event(completedEvent)
                .status(RegistrationStatus.APPROVED)
                .build();
    }

    @Test
    void markAttendancePresentOnCompletedEventSavesHoursAndIssuesCertificate() {
        when(eventRepository.findById(100L)).thenReturn(Optional.of(completedEvent));
        when(userRepository.findById(1L)).thenReturn(Optional.of(coordinator));
        when(registrationRepository.findById(200L)).thenReturn(Optional.of(approvedReg));
        when(attendanceRepository.findByRegistrationId(200L)).thenReturn(Optional.empty());
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(inv -> inv.getArgument(0));

        coordinatorService.markAttendance(1L, 100L, 200L, true, null);

        ArgumentCaptor<Attendance> captor = ArgumentCaptor.forClass(Attendance.class);
        verify(attendanceRepository).save(captor.capture());
        assertThat(captor.getValue().isPresent()).isTrue();
        assertThat(captor.getValue().getHoursCompleted()).isEqualTo(4.0);
        verify(certificateService).syncCertificateForRegistration(approvedReg);
    }

    @Test
    void markAttendanceAbsentResetsHoursToZeroAndDoesNotIssueCertificate() {
        when(eventRepository.findById(100L)).thenReturn(Optional.of(completedEvent));
        when(userRepository.findById(1L)).thenReturn(Optional.of(coordinator));
        when(registrationRepository.findById(200L)).thenReturn(Optional.of(approvedReg));
        when(attendanceRepository.findByRegistrationId(200L)).thenReturn(Optional.empty());
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(inv -> inv.getArgument(0));

        coordinatorService.markAttendance(1L, 100L, 200L, false, 4.0);

        ArgumentCaptor<Attendance> captor = ArgumentCaptor.forClass(Attendance.class);
        verify(attendanceRepository).save(captor.capture());
        assertThat(captor.getValue().isPresent()).isFalse();
        assertThat(captor.getValue().getHoursCompleted()).isEqualTo(0.0);
        verify(certificateService).syncCertificateForRegistration(approvedReg);
    }

    @Test
    void markAttendanceEnforcesCoordinatorOwnershipAndEventStatus() {
        when(eventRepository.findById(100L)).thenReturn(Optional.of(completedEvent));

        assertThatThrownBy(() -> coordinatorService.markAttendance(otherCoordinator.getId(), 100L, 200L, true, 4.0))
                .isInstanceOf(UnauthorizedAccessException.class);

        completedEvent.setStatus(EventStatus.UPCOMING);
        assertThatThrownBy(() -> coordinatorService.markAttendance(1L, 100L, 200L, true, 4.0))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Ongoing or Completed");
    }
}
