package com.community.volunteer.service.impl;

import com.community.volunteer.dto.*;
import com.community.volunteer.entity.*;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.exception.ResourceNotFoundException;
import com.community.volunteer.exception.UnauthorizedAccessException;
import com.community.volunteer.repository.AttendanceRepository;
import com.community.volunteer.repository.EventRepository;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.CertificateService;
import com.community.volunteer.service.CoordinatorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implementation of CoordinatorService enforcing strict coordinator ownership checks
 * and attendance-to-hours business rules.
 */
@Service
@RequiredArgsConstructor
public class CoordinatorServiceImpl implements CoordinatorService {

    private static final List<RegistrationStatus> ACTIVE_STATUSES =
            List.of(RegistrationStatus.PENDING, RegistrationStatus.APPROVED);

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final AttendanceRepository attendanceRepository;
    private final UserRepository userRepository;
    private final CertificateService certificateService;

    @Override
    @Transactional(readOnly = true)
    public List<EventSummaryDto> getAssignedEvents(Long coordinatorId) {
        return eventRepository.findByCoordinatorIdOrderByDateAscStartTimeAsc(coordinatorId)
                .stream()
                .map(this::toSummaryDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EventSummaryDto getAssignedEventDetail(Long coordinatorId, Long eventId) {
        Event event = getOwnedEvent(coordinatorId, eventId);
        return toSummaryDto(event);
    }

    @Override
    @Transactional(readOnly = true)
    public CoordinatorEventUpdateDto getEventUpdateForm(Long coordinatorId, Long eventId) {
        Event event = getOwnedEvent(coordinatorId, eventId);
        CoordinatorEventUpdateDto dto = new CoordinatorEventUpdateDto();
        dto.setDescription(event.getDescription());
        dto.setLocation(event.getLocation());
        dto.setStartTime(event.getStartTime());
        dto.setEndTime(event.getEndTime());
        dto.setDurationHours(event.getDurationHours());
        dto.setStatus(event.getStatus());
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistrationViewDto> getRegistrationsForAssignedEvent(Long coordinatorId, Long eventId) {
        getOwnedEvent(coordinatorId, eventId);
        return registrationRepository.findByEventIdOrderByRegisteredAtDesc(eventId)
                .stream()
                .map(RegistrationViewDto::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceBatchForm buildAttendanceForm(Long coordinatorId, Long eventId) {
        Event event = getOwnedEvent(coordinatorId, eventId);
        List<Registration> approvedRegs =
                registrationRepository.findByEventIdAndStatus(eventId, RegistrationStatus.APPROVED);

        AttendanceBatchForm form = new AttendanceBatchForm();
        List<AttendanceEntryDto> entries = approvedRegs.stream().map(reg -> {
            Attendance existing = reg.getAttendance();
            boolean present = existing != null && existing.isPresent();
            double hours = existing != null ? existing.getHoursCompleted() : event.getDurationHours();
            return new AttendanceEntryDto(
                    reg.getId(),
                    reg.getVolunteer().getName(),
                    reg.getVolunteer().getEmail(),
                    present,
                    hours
            );
        }).toList();
        form.setEntries(entries);
        return form;
    }

    @Override
    @Transactional
    public void updateAssignedEvent(Long coordinatorId, Long eventId, CoordinatorEventUpdateDto dto) {
        Event event = getOwnedEvent(coordinatorId, eventId);
        if (!dto.getEndTime().isAfter(dto.getStartTime())) {
            throw new BusinessException("End time must be after start time.");
        }

        event.setDescription(dto.getDescription().trim());
        event.setLocation(dto.getLocation().trim());
        event.setStartTime(dto.getStartTime());
        event.setEndTime(dto.getEndTime());
        event.setDurationHours(dto.getDurationHours());
        event.setStatus(dto.getStatus());
        eventRepository.save(event);

        if (dto.getStatus() == EventStatus.COMPLETED) {
            certificateService.issueCertificatesForCompletedEvent(eventId);
        }
    }

    @Override
    @Transactional
    public void completeEvent(Long coordinatorId, Long eventId) {
        Event event = getOwnedEvent(coordinatorId, eventId);
        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new BusinessException("Cannot mark a cancelled event as completed.");
        }
        event.setStatus(EventStatus.COMPLETED);
        eventRepository.save(event);
        certificateService.issueCertificatesForCompletedEvent(eventId);
    }

    @Override
    @Transactional
    public void markAttendance(Long coordinatorId, Long eventId, Long registrationId,
                               boolean present, Double hoursCompleted) {
        Event event = getOwnedEvent(coordinatorId, eventId);
        validateAttendanceEligible(event);

        User coordinator = userRepository.findById(coordinatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Coordinator not found with id: " + coordinatorId));

        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Registration not found with id: " + registrationId));

        if (!registration.getEvent().getId().equals(event.getId())) {
            throw new BusinessException("Registration does not belong to this event.");
        }
        if (registration.getStatus() != RegistrationStatus.APPROVED) {
            throw new BusinessException("Attendance can only be marked for approved registrations.");
        }

        double effectiveHours = 0.0;
        if (present) {
            effectiveHours = (hoursCompleted != null && hoursCompleted > 0.0)
                    ? hoursCompleted
                    : event.getDurationHours();
            if (effectiveHours > 24.0) {
                throw new BusinessException("Completed hours cannot exceed 24.0 for a single event.");
            }
        }

        Attendance attendance = attendanceRepository.findByRegistrationId(registrationId)
                .orElseGet(() -> Attendance.builder().registration(registration).build());

        attendance.setPresent(present);
        attendance.setHoursCompleted(effectiveHours);
        attendance.setMarkedBy(coordinator);
        Attendance saved = attendanceRepository.save(attendance);
        registration.setAttendance(saved);

        if (event.getStatus() == EventStatus.COMPLETED && present) {
            certificateService.issueCertificateIfEligible(registration);
        }
    }

    @Override
    @Transactional
    public void saveBatchAttendance(Long coordinatorId, Long eventId, AttendanceBatchForm form) {
        if (form == null || form.getEntries() == null || form.getEntries().isEmpty()) {
            throw new BusinessException("No approved volunteers to record attendance for.");
        }
        for (AttendanceEntryDto entry : form.getEntries()) {
            markAttendance(coordinatorId, eventId, entry.getRegistrationId(),
                    entry.isPresent(), entry.getHoursCompleted());
        }
    }

    private Event getOwnedEvent(Long coordinatorId, Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));
        if (event.getCoordinator() == null || !event.getCoordinator().getId().equals(coordinatorId)) {
            throw new UnauthorizedAccessException("You are only authorized to manage events assigned to you.");
        }
        return event;
    }

    private void validateAttendanceEligible(Event event) {
        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new BusinessException("Attendance cannot be marked for a cancelled event.");
        }
        if (event.getStatus() == EventStatus.UPCOMING) {
            throw new BusinessException("Move the event status to Ongoing or Completed before marking attendance.");
        }
    }

    private EventSummaryDto toSummaryDto(Event event) {
        long activeCount = registrationRepository.countByEventIdAndStatusIn(event.getId(), ACTIVE_STATUSES);
        boolean hasAny = registrationRepository.existsByEventId(event.getId());
        return EventSummaryDto.from(event, activeCount, hasAny);
    }
}
