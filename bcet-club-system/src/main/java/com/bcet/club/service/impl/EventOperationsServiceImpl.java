package com.bcet.club.service.impl;

import com.bcet.club.dto.AttendanceBatchForm;
import com.bcet.club.dto.AttendanceEntryDto;
import com.bcet.club.dto.RegistrationViewDto;
import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.ResourceNotFoundException;
import com.bcet.club.exception.UnauthorizedAccessException;
import com.bcet.club.repository.*;
import com.bcet.club.service.CertificateService;
import com.bcet.club.service.EventOperationsService;
import com.bcet.club.service.NotificationService;
import com.bcet.club.util.CsvExportHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Implementation of EventOperationsService enforcing Club Head ownership checks,
 * capacity constraints on approval, attendance eligibility, and QR check-in validation.
 */
@Service
@RequiredArgsConstructor
public class EventOperationsServiceImpl implements EventOperationsService {

    private static final List<RegistrationStatus> ACTIVE_STATUSES =
            List.of(RegistrationStatus.PENDING, RegistrationStatus.APPROVED);

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final AttendanceRepository attendanceRepository;
    private final ClubMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final CertificateService certificateService;
    private final NotificationService notificationService;
    private final CsvExportHelper csvExportHelper;

    @Override
    @Transactional(readOnly = true)
    public List<RegistrationViewDto> getRegistrationsForEvent(Long eventId, Long actorId, boolean isSuperAdmin) {
        Event event = getEvent(eventId);
        enforceAccess(event, actorId, isSuperAdmin);
        return registrationRepository.findByEventIdOrderByRegisteredAtDesc(eventId)
                .stream()
                .map(RegistrationViewDto::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RegistrationViewDto> searchRegistrationsForEvent(
            Long eventId, String keyword, RegistrationStatus status,
            Pageable pageable, Long actorId, boolean isSuperAdmin) {
        Event event = getEvent(eventId);
        enforceAccess(event, actorId, isSuperAdmin);

        String q = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;
        List<RegistrationViewDto> filtered = registrationRepository.findByEventIdOrderByRegisteredAtDesc(eventId)
                .stream()
                .map(RegistrationViewDto::from)
                .filter(r -> status == null || r.getStatus() == status)
                .filter(r -> q == null
                        || containsIgnoreCase(r.getStudentName(), q)
                        || containsIgnoreCase(r.getStudentEmail(), q)
                        || containsIgnoreCase(r.getStudentRollNumber(), q)
                        || containsIgnoreCase(r.getStudentPhone(), q))
                .toList();

        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<RegistrationViewDto> slice = start >= filtered.size() ? List.of() : filtered.subList(start, end);
        return new PageImpl<>(slice, pageable, filtered.size());
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistrationViewDto> getAllRegistrationsForAdmin(RegistrationStatus status) {
        List<Registration> regs = registrationRepository.findAllByOrderByRegisteredAtDesc();
        return regs.stream()
                .filter(r -> status == null || r.getStatus() == status)
                .map(RegistrationViewDto::from)
                .toList();
    }

    @Override
    @Transactional
    public void approveRegistration(Long registrationId, Long actorId, boolean isSuperAdmin) {
        Registration reg = getRegistration(registrationId);
        Event event = reg.getEvent();
        enforceAccess(event, actorId, isSuperAdmin);

        if (reg.getStatus() == RegistrationStatus.CANCELLED) {
            throw new BusinessException("Cancelled registrations cannot be approved.");
        }
        if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.COMPLETED) {
            throw new BusinessException("Cannot approve registration for a cancelled or completed event.");
        }

        if (reg.getStatus() == RegistrationStatus.REJECTED) {
            long activeCount = registrationRepository.countByEventIdAndStatusIn(event.getId(), ACTIVE_STATUSES);
            if (activeCount >= event.getMaxCapacity()) {
                throw new BusinessException("Event has already reached maximum capacity.");
            }
        }

        reg.setStatus(RegistrationStatus.APPROVED);
        registrationRepository.save(reg);
        notificationService.notifyUser(
                reg.getStudent(),
                "Your registration for \"" + event.getTitle() + "\" (" + event.getClub().getName() + ") has been approved!",
                NotificationType.REGISTRATION_APPROVED);
    }

    @Override
    @Transactional
    public void rejectRegistration(Long registrationId, Long actorId, boolean isSuperAdmin) {
        Registration reg = getRegistration(registrationId);
        Event event = reg.getEvent();
        enforceAccess(event, actorId, isSuperAdmin);

        if (reg.getStatus() == RegistrationStatus.CANCELLED) {
            throw new BusinessException("Cancelled registrations cannot be rejected.");
        }

        reg.setStatus(RegistrationStatus.REJECTED);
        registrationRepository.save(reg);
        notificationService.notifyUser(
                reg.getStudent(),
                "Your registration for \"" + event.getTitle() + "\" was not approved.",
                NotificationType.REGISTRATION_REJECTED);
    }

    @Override
    @Transactional
    public void startEvent(Long eventId, Long actorId, boolean isSuperAdmin) {
        Event event = getEvent(eventId);
        enforceAccess(event, actorId, isSuperAdmin);
        if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.COMPLETED) {
            throw new BusinessException("Only upcoming events can be started.");
        }
        if (event.getQrCheckInToken() == null || event.getQrCheckInToken().isBlank()) {
            event.setQrCheckInToken(java.util.UUID.randomUUID().toString());
        }
        event.setStatus(EventStatus.ONGOING);
        eventRepository.save(event);
    }

    @Override
    @Transactional
    public void completeEvent(Long eventId, Long actorId, boolean isSuperAdmin) {
        Event event = getEvent(eventId);
        enforceAccess(event, actorId, isSuperAdmin);
        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new BusinessException("Cancelled events cannot be marked as completed.");
        }
        event.setStatus(EventStatus.COMPLETED);
        eventRepository.save(event);

        if (event.isCertificateEnabled()) {
            certificateService.publishCertificatesForEvent(eventId, actorId, isSuperAdmin);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceBatchForm buildAttendanceForm(Long eventId, Long actorId, boolean isSuperAdmin) {
        Event event = getEvent(eventId);
        enforceAccess(event, actorId, isSuperAdmin);

        List<Registration> approvedRegs =
                registrationRepository.findByEventIdAndStatus(eventId, RegistrationStatus.APPROVED);

        AttendanceBatchForm form = new AttendanceBatchForm();
        List<AttendanceEntryDto> entries = approvedRegs.stream().map(reg -> {
            User student = reg.getStudent();
            boolean present = reg.getAttendance() != null && reg.getAttendance().isPresent();
            return new AttendanceEntryDto(
                    reg.getId(),
                    student.getName(),
                    student.getRollNumber(),
                    student.getDepartment() != null ? student.getDepartment().name() : "-",
                    present
            );
        }).toList();
        form.setEntries(entries);
        return form;
    }

    @Override
    @Transactional
    public void saveBatchAttendance(Long eventId, AttendanceBatchForm form, Long actorId, boolean isSuperAdmin) {
        if (form == null || form.getEntries() == null || form.getEntries().isEmpty()) {
            throw new BusinessException("No approved students found for attendance.");
        }
        for (AttendanceEntryDto entry : form.getEntries()) {
            markAttendance(eventId, entry.getRegistrationId(), entry.isPresent(), actorId, isSuperAdmin);
        }
    }

    @Override
    @Transactional
    public void markAttendance(Long eventId, Long registrationId, boolean present, Long actorId, boolean isSuperAdmin) {
        Event event = getEvent(eventId);
        enforceAccess(event, actorId, isSuperAdmin);

        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new BusinessException("Cannot mark attendance for a cancelled event.");
        }
        if (event.getStatus() == EventStatus.UPCOMING) {
            throw new BusinessException("Start the event (Ongoing) or mark it Completed before recording attendance.");
        }

        Registration reg = getRegistration(registrationId);
        if (!reg.getEvent().getId().equals(eventId)) {
            throw new BusinessException("Registration does not belong to this event.");
        }
        if (reg.getStatus() != RegistrationStatus.APPROVED) {
            throw new BusinessException("Attendance can only be recorded for approved registrations.");
        }

        User marker = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + actorId));

        Attendance attendance = attendanceRepository.findByRegistrationId(registrationId)
                .orElseGet(() -> Attendance.builder().registration(reg).build());
        attendance.setPresent(present);
        attendance.setMarkedBy(marker);
        Attendance saved = attendanceRepository.save(attendance);
        reg.setAttendance(saved);
    }

    @Override
    @Transactional
    public void checkInByQrToken(Long studentId, Long eventId, String token) {
        Event event = getEvent(eventId);
        if (event.getStatus() != EventStatus.ONGOING) {
            throw new BusinessException("QR check-in is only active while the event is Ongoing.");
        }
        if (token == null || !token.equals(event.getQrCheckInToken())) {
            throw new BusinessException("Invalid QR check-in code.");
        }

        Registration reg = registrationRepository.findByStudentIdAndEventId(studentId, eventId)
                .orElseThrow(() -> new BusinessException("You are not registered for this event."));

        if (reg.getStatus() != RegistrationStatus.APPROVED) {
            throw new BusinessException("Only approved registrations can check in via QR.");
        }

        User student = reg.getStudent();
        Attendance attendance = attendanceRepository.findByRegistrationId(reg.getId())
                .orElseGet(() -> Attendance.builder().registration(reg).build());
        attendance.setPresent(true);
        attendance.setMarkedBy(student);
        Attendance saved = attendanceRepository.save(attendance);
        reg.setAttendance(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public String exportEventParticipantsCsv(Long eventId, Long actorId, boolean isSuperAdmin) {
        List<RegistrationViewDto> regs = getRegistrationsForEvent(eventId, actorId, isSuperAdmin);
        StringBuilder sb = new StringBuilder();
        sb.append("Student Name,Roll Number,Department,Year,Email,Registration Status,Attendance\n");
        for (RegistrationViewDto r : regs) {
            String att = r.getAttendancePresent() == null ? "Not Marked"
                    : (r.getAttendancePresent() ? "Present" : "Absent");
            sb.append(escapeCsv(r.getStudentName())).append(',')
              .append(escapeCsv(r.getStudentRollNumber())).append(',')
              .append(r.getStudentDepartment() != null ? r.getStudentDepartment().name() : "").append(',')
              .append(r.getStudentYear() != null ? r.getStudentYear() : "").append(',')
              .append(escapeCsv(r.getStudentEmail())).append(',')
              .append(escapeCsv(r.getStatus().getDisplayName())).append(',')
              .append(att).append('\n');
        }
        return sb.toString();
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportEventRegistrationsCsvBytes(Long eventId, Long actorId, boolean isSuperAdmin) {
        List<RegistrationViewDto> regs = getRegistrationsForEvent(eventId, actorId, isSuperAdmin);
        String[] headers = {
                "Sl. No.", "Name", "Email", "Phone", "Roll Number",
                "Department", "Year", "Registration Status", "Registered At", "Attendance"
        };
        DateTimeFormatter tsFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        List<List<Object>> rows = new ArrayList<>();
        int idx = 1;
        for (RegistrationViewDto r : regs) {
            rows.add(List.of(
                    idx++,
                    safeStr(r.getStudentName()),
                    safeStr(r.getStudentEmail()),
                    safeStr(r.getStudentPhone()),
                    safeStr(r.getStudentRollNumber()),
                    r.getStudentDepartment() != null ? r.getStudentDepartment().name() : "",
                    r.getStudentYear() != null ? String.valueOf(r.getStudentYear()) : "",
                    r.getStatus().getDisplayName(),
                    r.getRegisteredAt() != null ? r.getRegisteredAt().format(tsFmt) : "",
                    r.getAttendanceLabel()
            ));
        }
        return csvExportHelper.writeCsvWithBom(headers, rows);
    }

    @Override
    @Transactional(readOnly = true)
    public String buildEventRegistrationsCsvFilename(Long eventId) {
        Event event = getEvent(eventId);
        return csvExportHelper.buildRegistrationsFilename(event.getClub().getName(), event.getTitle());
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportAllRegistrationsCsvBytes() {
        List<RegistrationViewDto> regs = getAllRegistrationsForAdmin(null);
        String[] headers = {
                "Sl. No.", "Club Name", "Event Name", "Event Dates",
                "Name", "Email", "Phone", "Roll Number", "Department", "Year",
                "Registration Status", "Registered At", "Attendance"
        };
        DateTimeFormatter tsFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        List<List<Object>> rows = new ArrayList<>();
        int idx = 1;
        for (RegistrationViewDto r : regs) {
            rows.add(List.of(
                    idx++,
                    safeStr(r.getClubName()),
                    safeStr(r.getEventTitle()),
                    safeStr(r.getFormattedEventDates()),
                    safeStr(r.getStudentName()),
                    safeStr(r.getStudentEmail()),
                    safeStr(r.getStudentPhone()),
                    safeStr(r.getStudentRollNumber()),
                    r.getStudentDepartment() != null ? r.getStudentDepartment().name() : "",
                    r.getStudentYear() != null ? String.valueOf(r.getStudentYear()) : "",
                    r.getStatus().getDisplayName(),
                    r.getRegisteredAt() != null ? r.getRegisteredAt().format(tsFmt) : "",
                    r.getAttendanceLabel()
            ));
        }
        return csvExportHelper.writeCsvWithBom(headers, rows);
    }

    private boolean containsIgnoreCase(String value, String queryLower) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(queryLower);
    }

    private String safeStr(String value) {
        return value != null ? value : "";
    }

    private Event getEvent(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));
    }

    private Registration getRegistration(Long regId) {
        return registrationRepository.findById(regId)
                .orElseThrow(() -> new ResourceNotFoundException("Registration not found with id: " + regId));
    }

    private void enforceAccess(Event event, Long actorId, boolean isSuperAdmin) {
        if (!isSuperAdmin && !membershipRepository.existsByUserIdAndClubIdAndPosition(
                actorId, event.getClub().getId(), ClubPosition.CLUB_HEAD)) {
            throw new UnauthorizedAccessException("You are only authorized to manage your own club's events.");
        }
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean quote = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        String escaped = value.replace("\"", "\"\"");
        return quote ? "\"" + escaped + "\"" : escaped;
    }
}
