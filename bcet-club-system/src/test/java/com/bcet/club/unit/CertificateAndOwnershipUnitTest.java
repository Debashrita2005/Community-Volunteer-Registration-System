package com.bcet.club.unit;

import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.UnauthorizedAccessException;
import com.bcet.club.repository.*;
import com.bcet.club.service.NotificationService;
import com.bcet.club.service.impl.CertificateServiceImpl;
import com.bcet.club.service.impl.EventOperationsServiceImpl;
import com.bcet.club.util.CertificatePdfGenerator;
import com.bcet.club.util.FileStorageService;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CertificateAndOwnershipUnitTest {

    @Mock private CertificateRepository certificateRepository;
    @Mock private CertificateConfigRepository certificateConfigRepository;
    @Mock private EventRepository eventRepository;
    @Mock private RegistrationRepository registrationRepository;
    @Mock private AttendanceRepository attendanceRepository;
    @Mock private ClubMembershipRepository membershipRepository;
    @Mock private UserRepository userRepository;
    @Mock private CertificatePdfGenerator pdfGenerator;
    @Mock private FileStorageService fileStorageService;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private CertificateServiceImpl certificateService;

    @InjectMocks
    private EventOperationsServiceImpl operationsService;

    private Club roboClub;
    private Event event;
    private User presentStudent;
    private User absentStudent;

    @BeforeEach
    void setUp() {
        roboClub = Club.builder().id(1L).name("Robonixx").code("ROBO").active(true).build();
        event = Event.builder()
                .id(50L)
                .title("Bot Building Bootcamp")
                .club(roboClub)
                .category(EventCategory.WORKSHOP)
                .dateFrom(LocalDate.of(2026, 10, 15))
                .dateTo(LocalDate.of(2026, 10, 15))
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(15, 0))
                .venue("Robotics Lab")
                .maxCapacity(50)
                .status(EventStatus.COMPLETED)
                .certificateEnabled(true)
                .build();
        presentStudent = User.builder().id(101L).name("Present Student").rollNumber("BCET-CSE-24-01").build();
        absentStudent = User.builder().id(102L).name("Absent Student").rollNumber("BCET-CSE-24-02").build();
    }

    @Test
    void issuesCertificatesOnlyForPresentStudentsOnCompletedEnabledEvent() {
        Registration presentReg = Registration.builder()
                .id(1L).student(presentStudent).event(event).status(RegistrationStatus.APPROVED).build();
        presentReg.setAttendance(Attendance.builder().id(11L).registration(presentReg).present(true).build());

        Registration absentReg = Registration.builder()
                .id(2L).student(absentStudent).event(event).status(RegistrationStatus.APPROVED).build();
        absentReg.setAttendance(Attendance.builder().id(12L).registration(absentReg).present(false).build());

        when(eventRepository.findById(50L)).thenReturn(Optional.of(event));
        when(membershipRepository.existsByUserIdAndClubIdAndPosition(5L, 1L, ClubPosition.CLUB_HEAD))
                .thenReturn(true);
        when(registrationRepository.findByEventIdAndStatus(50L, RegistrationStatus.APPROVED))
                .thenReturn(List.of(presentReg, absentReg));
        when(certificateRepository.findFirstByCertificateNumberStartingWithOrderByCertificateNumberDesc("BCET-ROBO-2026-"))
                .thenReturn(Optional.empty());
        when(certificateRepository.existsByStudentIdAndEventId(101L, 50L)).thenReturn(false);

        int count = certificateService.publishCertificatesForEvent(50L, 5L, false);
        assertThat(count).isEqualTo(1);
        verify(certificateRepository, times(1)).save(argThat(c ->
                c.getStudent().getId().equals(101L) && c.getCertificateNumber().equals("BCET-ROBO-2026-0001")));
        verify(notificationService, times(1))
                .notifyUser(eq(presentStudent), contains("BCET-ROBO-2026-0001"), eq(NotificationType.CERTIFICATE_READY));
    }

    @Test
    void blocksCertificateIssuanceWhenIncompleteOrDisabled() {
        when(eventRepository.findById(50L)).thenReturn(Optional.of(event));
        when(membershipRepository.existsByUserIdAndClubIdAndPosition(5L, 1L, ClubPosition.CLUB_HEAD))
                .thenReturn(true);

        event.setStatus(EventStatus.ONGOING);
        assertThatThrownBy(() -> certificateService.publishCertificatesForEvent(50L, 5L, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("COMPLETED");

        event.setStatus(EventStatus.COMPLETED);
        event.setCertificateEnabled(false);
        assertThatThrownBy(() -> certificateService.publishCertificatesForEvent(50L, 5L, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("disabled");
    }

    @Test
    void enforcesClubOwnershipAcrossCertificatesAndRegistrations() {
        when(eventRepository.findById(50L)).thenReturn(Optional.of(event));
        when(membershipRepository.existsByUserIdAndClubIdAndPosition(99L, 1L, ClubPosition.CLUB_HEAD))
                .thenReturn(false);

        assertThatThrownBy(() -> certificateService.publishCertificatesForEvent(50L, 99L, false))
                .isInstanceOf(UnauthorizedAccessException.class);

        Registration reg = Registration.builder()
                .id(77L).student(presentStudent).event(event).status(RegistrationStatus.PENDING).build();
        when(registrationRepository.findById(77L)).thenReturn(Optional.of(reg));

        assertThatThrownBy(() -> operationsService.approveRegistration(77L, 99L, false))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    void enforcesStudentIdorCheckOnCertificateDownload() {
        Certificate cert = Certificate.builder()
                .id(88L)
                .student(presentStudent)
                .event(event)
                .certificateNumber("BCET-ROBO-2026-0001")
                .issuedDate(LocalDate.now())
                .verificationCode("abc")
                .build();
        when(certificateRepository.findById(88L)).thenReturn(Optional.of(cert));

        assertThatThrownBy(() -> certificateService.generateCertificatePdf(88L, 102L, false))
                .isInstanceOf(UnauthorizedAccessException.class);
    }
}
