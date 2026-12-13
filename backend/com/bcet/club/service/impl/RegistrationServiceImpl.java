package com.bcet.club.service.impl;

import com.bcet.club.dto.RegistrationViewDto;
import com.bcet.club.dto.StudentDashboardDto;
import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.DuplicateResourceException;
import com.bcet.club.exception.ResourceNotFoundException;
import com.bcet.club.exception.UnauthorizedAccessException;
import com.bcet.club.repository.*;
import com.bcet.club.service.NotificationService;
import com.bcet.club.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Implementation of RegistrationService enforcing BCET registration limits,
 * deadlines, duplicate checks, auto/manual approval, and IDOR ownership.
 */
@Service
@RequiredArgsConstructor
public class RegistrationServiceImpl implements RegistrationService {

    private static final List<RegistrationStatus> ACTIVE_STATUSES =
            List.of(RegistrationStatus.PENDING, RegistrationStatus.APPROVED);

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final CertificateRepository certificateRepository;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public Registration registerStudentForEvent(Long studentId, Long eventId) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));

        if (!student.isActive() || student.getRole() != Role.STUDENT) {
            throw new BusinessException("Only active student accounts can register for events.");
        }

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        if (event.getClub() != null && !event.getClub().isActive()) {
            throw new BusinessException("Cannot register for an event belonging to an inactive club.");
        }

        if (event.getStatus() != EventStatus.UPCOMING) {
            throw new BusinessException("Registration is only open for upcoming events.");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDate endDay = event.getDateTo() != null ? event.getDateTo() : event.getDateFrom();
        if (LocalDateTime.of(endDay, event.getEndTime()).isBefore(now)) {
            throw new BusinessException("Cannot register for a past event.");
        }

        if (now.isAfter(event.getRegistrationDeadline())) {
            throw new BusinessException("The registration deadline for this event has passed.");
        }

        Optional<Registration> existingOpt =
                registrationRepository.findByStudentIdAndEventId(studentId, eventId);

        if (existingOpt.isPresent()) {
            Registration existing = existingOpt.get();
            if (existing.getStatus() == RegistrationStatus.PENDING
                    || existing.getStatus() == RegistrationStatus.APPROVED) {
                throw new DuplicateResourceException("You are already registered for this event.");
            }
            if (existing.getStatus() == RegistrationStatus.REJECTED) {
                throw new BusinessException("Your previous registration for this event was rejected.");
            }
        }

        long activeCount = registrationRepository.countByEventIdAndStatusIn(eventId, ACTIVE_STATUSES);
        if (activeCount >= event.getMaxCapacity()) {
            throw new BusinessException("This event has reached its maximum capacity.");
        }

        RegistrationStatus targetStatus = event.isAutoApprove()
                ? RegistrationStatus.APPROVED
                : RegistrationStatus.PENDING;

        Registration registration;
        if (existingOpt.isPresent()) {
            registration = existingOpt.get();
            registration.setStatus(targetStatus);
            registration.setRegisteredAt(now);
        } else {
            registration = Registration.builder()
                    .student(student)
                    .event(event)
                    .status(targetStatus)
                    .build();
        }

        Registration saved = registrationRepository.save(registration);
        if (targetStatus == RegistrationStatus.APPROVED) {
            notificationService.notifyUser(
                    student,
                    "Registration confirmed (auto-approved) for \"" + event.getTitle() + "\" on " + event.getDateFrom() + ".",
                    NotificationType.REGISTRATION_APPROVED);
        } else {
            notificationService.notifyUser(
                    student,
                    "Registration received for \"" + event.getTitle() + "\". Awaiting Club Head approval.",
                    NotificationType.REGISTRATION_RECEIVED);
        }
        return saved;
    }

    @Override
    @Transactional
    public void cancelRegistration(Long studentId, Long registrationId) {
        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Registration not found with id: " + registrationId));

        if (!registration.getStudent().getId().equals(studentId)) {
            throw new UnauthorizedAccessException("You are not authorized to cancel another student's registration.");
        }

        if (registration.getStatus() == RegistrationStatus.CANCELLED
                || registration.getStatus() == RegistrationStatus.REJECTED) {
            throw new BusinessException("This registration cannot be cancelled.");
        }

        Event event = registration.getEvent();
        LocalDateTime eventStart = LocalDateTime.of(event.getDateFrom(), event.getStartTime());
        if (event.getStatus() != EventStatus.UPCOMING || !eventStart.isAfter(LocalDateTime.now())) {
            throw new BusinessException("Registrations can only be cancelled before the event starts.");
        }

        registration.setStatus(RegistrationStatus.CANCELLED);
        registrationRepository.save(registration);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RegistrationViewDto> findStudentRegistration(Long studentId, Long eventId) {
        return registrationRepository.findByStudentIdAndEventId(studentId, eventId)
                .map(RegistrationViewDto::from);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentDashboardDto getStudentDashboard(Long studentId) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));

        List<RegistrationViewDto> allRegs = registrationRepository
                .findByStudentIdOrderByRegisteredAtDesc(studentId)
                .stream()
                .map(RegistrationViewDto::from)
                .toList();

        LocalDate today = LocalDate.now();
        List<RegistrationViewDto> upcoming = allRegs.stream()
                .filter(r -> (r.getEventStatus() == EventStatus.UPCOMING || r.getEventStatus() == EventStatus.ONGOING)
                        && !r.getEventDate().isBefore(today))
                .toList();

        List<RegistrationViewDto> past = allRegs.stream()
                .filter(r -> r.getEventStatus() == EventStatus.COMPLETED
                        || r.getEventStatus() == EventStatus.CANCELLED
                        || r.getEventDate().isBefore(today))
                .toList();

        long activeUpcomingCount = upcoming.stream()
                .filter(r -> r.getStatus() == RegistrationStatus.PENDING
                        || r.getStatus() == RegistrationStatus.APPROVED)
                .count();

        long attendedCount = allRegs.stream()
                .filter(r -> r.getEventStatus() == EventStatus.COMPLETED
                        && Boolean.TRUE.equals(r.getAttendancePresent()))
                .count();

        long certsCount = certificateRepository.findByStudentIdOrderByIssuedDateDesc(studentId).size();

        return StudentDashboardDto.builder()
                .studentName(student.getName())
                .studentEmail(student.getEmail())
                .rollNumber(student.getRollNumber())
                .department(student.getDepartment())
                .year(student.getYear())
                .section(student.getSection())
                .attendedCount(attendedCount)
                .upcomingCount(activeUpcomingCount)
                .certificatesCount(certsCount)
                .upcomingRegistrations(upcoming)
                .pastRegistrations(past)
                .build();
    }
}
