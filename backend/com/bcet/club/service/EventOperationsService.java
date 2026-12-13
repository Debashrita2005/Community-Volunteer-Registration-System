package com.bcet.club.service;

import com.bcet.club.dto.AttendanceBatchForm;
import com.bcet.club.dto.RegistrationViewDto;
import com.bcet.club.entity.RegistrationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Service interface for registration approvals, attendance marking, QR check-in,
 * event completion, paginated participant review, and injection-safe CSV export.
 */
public interface EventOperationsService {

    List<RegistrationViewDto> getRegistrationsForEvent(Long eventId, Long actorId, boolean isSuperAdmin);

    Page<RegistrationViewDto> searchRegistrationsForEvent(
            Long eventId, String keyword, RegistrationStatus status,
            Pageable pageable, Long actorId, boolean isSuperAdmin);

    List<RegistrationViewDto> getAllRegistrationsForAdmin(RegistrationStatus status);

    void approveRegistration(Long registrationId, Long actorId, boolean isSuperAdmin);

    void rejectRegistration(Long registrationId, Long actorId, boolean isSuperAdmin);

    void startEvent(Long eventId, Long actorId, boolean isSuperAdmin);

    void completeEvent(Long eventId, Long actorId, boolean isSuperAdmin);

    AttendanceBatchForm buildAttendanceForm(Long eventId, Long actorId, boolean isSuperAdmin);

    void saveBatchAttendance(Long eventId, AttendanceBatchForm form, Long actorId, boolean isSuperAdmin);

    void markAttendance(Long eventId, Long registrationId, boolean present, Long actorId, boolean isSuperAdmin);

    void checkInByQrToken(Long studentId, Long eventId, String token);

    String exportEventParticipantsCsv(Long eventId, Long actorId, boolean isSuperAdmin);

    byte[] exportEventRegistrationsCsvBytes(Long eventId, Long actorId, boolean isSuperAdmin);

    String buildEventRegistrationsCsvFilename(Long eventId);

    byte[] exportAllRegistrationsCsvBytes();
}
