package com.community.volunteer.service.impl;

import com.community.volunteer.dto.AttendanceViewDto;
import com.community.volunteer.dto.RegistrationViewDto;
import com.community.volunteer.dto.VolunteerDashboardDto;
import com.community.volunteer.entity.*;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.exception.DuplicateResourceException;
import com.community.volunteer.exception.ResourceNotFoundException;
import com.community.volunteer.exception.UnauthorizedAccessException;
import com.community.volunteer.repository.AttendanceRepository;
import com.community.volunteer.repository.EventRepository;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.NotificationService;
import com.community.volunteer.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Implementation of RegistrationService enforcing capacity, duplicate, ownership, and time-window rules.
 */
@Service
@RequiredArgsConstructor
public class RegistrationServiceImpl implements RegistrationService {

    private static final List<RegistrationStatus> ACTIVE_STATUSES =
            List.of(RegistrationStatus.PENDING, RegistrationStatus.APPROVED);

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final AttendanceRepository attendanceRepository;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public Registration registerForEvent(Long volunteerId, Long eventId) {
        User volunteer = userRepository.findById(volunteerId)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer not found with id: " + volunteerId));

        if (!volunteer.isActive() || volunteer.getRole() != Role.VOLUNTEER) {
            throw new BusinessException("Only active volunteers can register for events.");
        }

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        if (event.getStatus() != EventStatus.UPCOMING) {
            throw new BusinessException("Registration is only open for upcoming events.");
        }

        LocalDateTime eventStart = LocalDateTime.of(event.getDate(), event.getStartTime());
        if (eventStart.isBefore(LocalDateTime.now())) {
            throw new BusinessException("Cannot register for a past event.");
        }

        Optional<Registration> existingOpt =
                registrationRepository.findByVolunteerIdAndEventId(volunteerId, eventId);

        if (existingOpt.isPresent()) {
            Registration existing = existingOpt.get();
            if (existing.getStatus() == RegistrationStatus.PENDING
                    || existing.getStatus() == RegistrationStatus.APPROVED) {
                throw new DuplicateResourceException("You are already registered for this event.");
            }
            if (existing.getStatus() == RegistrationStatus.REJECTED) {
                throw new BusinessException("Your registration for this event was rejected.");
            }
        }

        long activeCount = registrationRepository.countByEventIdAndStatusIn(eventId, ACTIVE_STATUSES);
        if (activeCount >= event.getMaxCapacity()) {
            throw new BusinessException("This event has reached its maximum capacity.");
        }

        Registration registration;
        if (existingOpt.isPresent()) {
            // Re-activate a previously cancelled registration to respect unique (volunteer_id, event_id)
            registration = existingOpt.get();
            registration.setStatus(RegistrationStatus.PENDING);
            registration.setRegisteredAt(LocalDateTime.now());
        } else {
            registration = Registration.builder()
                    .volunteer(volunteer)
                    .event(event)
                    .status(RegistrationStatus.PENDING)
                    .build();
        }

        Registration saved = registrationRepository.save(registration);
        notificationService.notifyUser(
                volunteer,
                String.format("Your registration for '%s' on %s was submitted and is pending approval.",
                        event.getName(), event.getDate()),
                NotificationType.REGISTRATION_SUCCESS,
                "Registration Submitted: " + event.getName());
        return saved;
    }

    @Override
    @Transactional
    public void cancelRegistration(Long volunteerId, Long registrationId) {
        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Registration not found with id: " + registrationId));

        if (!registration.getVolunteer().getId().equals(volunteerId)) {
            throw new UnauthorizedAccessException("You are not authorized to cancel this registration.");
        }

        if (registration.getStatus() == RegistrationStatus.CANCELLED
                || registration.getStatus() == RegistrationStatus.REJECTED) {
            throw new BusinessException("This registration cannot be cancelled.");
        }

        Event event = registration.getEvent();
        LocalDateTime eventStart = LocalDateTime.of(event.getDate(), event.getStartTime());
        if (event.getStatus() != EventStatus.UPCOMING || !eventStart.isAfter(LocalDateTime.now())) {
            throw new BusinessException("Registrations can only be cancelled before the event starts.");
        }

        registration.setStatus(RegistrationStatus.CANCELLED);
        registrationRepository.save(registration);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RegistrationViewDto> findVolunteerRegistrationForEvent(Long volunteerId, Long eventId) {
        return registrationRepository.findByVolunteerIdAndEventId(volunteerId, eventId)
                .map(RegistrationViewDto::from);
    }

    @Override
    @Transactional(readOnly = true)
    public VolunteerDashboardDto getVolunteerDashboard(Long volunteerId) {
        User volunteer = userRepository.findById(volunteerId)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer not found with id: " + volunteerId));

        List<RegistrationViewDto> allRegistrations = registrationRepository
                .findByVolunteerIdOrderByRegisteredAtDesc(volunteerId)
                .stream()
                .map(RegistrationViewDto::from)
                .toList();

        LocalDate today = LocalDate.now();
        List<RegistrationViewDto> upcoming = allRegistrations.stream()
                .filter(r -> (r.getEventStatus() == EventStatus.UPCOMING || r.getEventStatus() == EventStatus.ONGOING)
                        && !r.getEventDate().isBefore(today))
                .toList();

        List<RegistrationViewDto> completedOrPast = allRegistrations.stream()
                .filter(r -> r.getEventStatus() == EventStatus.COMPLETED
                        || r.getEventStatus() == EventStatus.CANCELLED
                        || r.getEventDate().isBefore(today))
                .toList();

        List<AttendanceViewDto> attendanceRecords = attendanceRepository
                .findByRegistrationVolunteerIdOrderByMarkedAtDesc(volunteerId)
                .stream()
                .map(AttendanceViewDto::from)
                .toList();

        Double totalHours = attendanceRepository.sumCompletedHoursByVolunteerId(volunteerId);

        long activeUpcomingCount = upcoming.stream()
                .filter(r -> r.getStatus() == RegistrationStatus.PENDING
                        || r.getStatus() == RegistrationStatus.APPROVED)
                .count();

        long completedActivityCount = completedOrPast.stream()
                .filter(r -> r.getEventStatus() == EventStatus.COMPLETED
                        && Boolean.TRUE.equals(r.getAttendancePresent()))
                .count();

        return VolunteerDashboardDto.builder()
                .volunteerName(volunteer.getName())
                .volunteerEmail(volunteer.getEmail())
                .volunteerPhone(volunteer.getPhone())
                .volunteerAddress(volunteer.getAddress())
                .memberSince(volunteer.getCreatedAt())
                .totalHours(totalHours != null ? totalHours : 0.0)
                .upcomingCount(activeUpcomingCount)
                .completedCount(completedActivityCount)
                .upcomingRegistrations(upcoming)
                .completedOrPastRegistrations(completedOrPast)
                .attendanceRecords(attendanceRecords)
                .build();
    }
}
