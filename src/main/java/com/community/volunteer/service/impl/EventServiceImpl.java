package com.community.volunteer.service.impl;

import com.community.volunteer.dto.EventFormDto;
import com.community.volunteer.dto.EventSearchCriteria;
import com.community.volunteer.dto.EventSummaryDto;
import com.community.volunteer.entity.Event;
import com.community.volunteer.entity.EventStatus;
import com.community.volunteer.entity.NotificationType;
import com.community.volunteer.entity.Registration;
import com.community.volunteer.entity.RegistrationStatus;
import com.community.volunteer.entity.Role;
import com.community.volunteer.entity.User;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.exception.ResourceNotFoundException;
import com.community.volunteer.repository.EventRepository;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.repository.specification.EventSpecification;
import com.community.volunteer.service.CertificateService;
import com.community.volunteer.service.EventService;
import com.community.volunteer.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementation of EventService handling admin event lifecycle and public search/filters.
 */
@Service
@RequiredArgsConstructor
public class EventServiceImpl implements EventService {

    private static final List<RegistrationStatus> ACTIVE_STATUSES =
            List.of(RegistrationStatus.PENDING, RegistrationStatus.APPROVED);

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final CertificateService certificateService;

    @Override
    @Transactional(readOnly = true)
    public Page<EventSummaryDto> searchEvents(EventSearchCriteria criteria, Pageable pageable) {
        Page<Event> page = eventRepository.findAll(EventSpecification.withCriteria(criteria), pageable);
        if (page.isEmpty()) {
            return Page.empty(pageable);
        }

        List<Long> eventIds = page.getContent().stream().map(Event::getId).toList();
        Map<Long, Long> activeCounts = registrationRepository.countActiveByEventIds(eventIds, ACTIVE_STATUSES)
                .stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
        Set<Long> eventsWithRegs = new HashSet<>(registrationRepository.findEventIdsWithAnyRegistration(eventIds));

        return page.map(ev -> EventSummaryDto.from(
                ev,
                activeCounts.getOrDefault(ev.getId(), 0L),
                eventsWithRegs.contains(ev.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public Event getEventById(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public EventSummaryDto getEventSummary(Long id) {
        return toSummaryDto(getEventById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public EventFormDto getEventFormById(Long id) {
        Event event = getEventById(id);
        EventFormDto dto = new EventFormDto();
        dto.setId(event.getId());
        dto.setName(event.getName());
        dto.setDescription(event.getDescription());
        dto.setCategory(event.getCategory());
        dto.setDate(event.getDate());
        dto.setStartTime(event.getStartTime());
        dto.setEndTime(event.getEndTime());
        dto.setLocation(event.getLocation());
        dto.setMaxCapacity(event.getMaxCapacity());
        dto.setStatus(event.getStatus());
        dto.setDurationHours(event.getDurationHours());
        if (event.getCoordinator() != null) {
            dto.setCoordinatorId(event.getCoordinator().getId());
        }
        return dto;
    }

    @Override
    @Transactional
    public Event createEvent(EventFormDto dto) {
        validateTimeRange(dto);
        User coordinator = resolveCoordinator(dto.getCoordinatorId());

        Event event = Event.builder()
                .name(dto.getName().trim())
                .description(dto.getDescription().trim())
                .category(dto.getCategory())
                .date(dto.getDate())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .location(dto.getLocation().trim())
                .maxCapacity(dto.getMaxCapacity())
                .status(dto.getStatus() != null ? dto.getStatus() : EventStatus.UPCOMING)
                .coordinator(coordinator)
                .durationHours(dto.getDurationHours())
                .build();

        return eventRepository.save(event);
    }

    @Override
    @Transactional
    public Event updateEvent(Long id, EventFormDto dto) {
        validateTimeRange(dto);
        Event event = getEventById(id);
        EventStatus previousStatus = event.getStatus();

        long activeCount = getActiveRegistrationCount(id);
        if (dto.getMaxCapacity() < activeCount) {
            throw new BusinessException("Capacity cannot be less than current active registrations (" + activeCount + ").");
        }

        event.setName(dto.getName().trim());
        event.setDescription(dto.getDescription().trim());
        event.setCategory(dto.getCategory());
        event.setDate(dto.getDate());
        event.setStartTime(dto.getStartTime());
        event.setEndTime(dto.getEndTime());
        event.setLocation(dto.getLocation().trim());
        event.setMaxCapacity(dto.getMaxCapacity());
        event.setStatus(dto.getStatus());
        event.setCoordinator(resolveCoordinator(dto.getCoordinatorId()));
        event.setDurationHours(dto.getDurationHours());

        Event saved = eventRepository.save(event);
        if (previousStatus != EventStatus.CANCELLED && saved.getStatus() == EventStatus.CANCELLED) {
            notifyEventCancelled(saved);
        } else if (previousStatus != EventStatus.COMPLETED && saved.getStatus() == EventStatus.COMPLETED) {
            certificateService.issueCertificatesForCompletedEvent(saved.getId());
        }
        return saved;
    }

    @Override
    @Transactional
    public void cancelEvent(Long id) {
        Event event = getEventById(id);
        if (event.getStatus() == EventStatus.COMPLETED) {
            throw new BusinessException("Completed events cannot be cancelled.");
        }
        event.setStatus(EventStatus.CANCELLED);
        eventRepository.save(event);
        notifyEventCancelled(event);
    }

    private void notifyEventCancelled(Event event) {
        List<Registration> registrations = registrationRepository.findByEventIdOrderByRegisteredAtDesc(event.getId());
        for (Registration reg : registrations) {
            if (reg.getStatus() == RegistrationStatus.PENDING || reg.getStatus() == RegistrationStatus.APPROVED) {
                notificationService.notifyUser(
                        reg.getVolunteer(),
                        String.format("Notice: The event '%s' scheduled for %s has been cancelled.",
                                event.getName(), event.getDate()),
                        NotificationType.EVENT_CANCELLED,
                        "Event Cancelled: " + event.getName());
            }
        }
    }

    @Override
    @Transactional
    public void deleteEvent(Long id) {
        Event event = getEventById(id);
        if (registrationRepository.existsByEventId(id)) {
            throw new BusinessException(
                    "Cannot delete event '" + event.getName() + "' because it has existing registrations. Cancel it instead.");
        }
        eventRepository.delete(event);
    }

    @Override
    @Transactional(readOnly = true)
    public long getActiveRegistrationCount(Long eventId) {
        return registrationRepository.countByEventIdAndStatusIn(eventId, ACTIVE_STATUSES);
    }

    private EventSummaryDto toSummaryDto(Event event) {
        long activeCount = getActiveRegistrationCount(event.getId());
        boolean hasAnyRegistrations = registrationRepository.existsByEventId(event.getId());
        return EventSummaryDto.from(event, activeCount, hasAnyRegistrations);
    }

    private void validateTimeRange(EventFormDto dto) {
        if (dto.getStartTime() != null && dto.getEndTime() != null
                && !dto.getEndTime().isAfter(dto.getStartTime())) {
            throw new BusinessException("End time must be after start time.");
        }
    }

    private User resolveCoordinator(Long coordinatorId) {
        if (coordinatorId == null) {
            return null;
        }
        User coordinator = userRepository.findById(coordinatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Coordinator not found with id: " + coordinatorId));
        if (coordinator.getRole() != Role.COORDINATOR || !coordinator.isActive()) {
            throw new BusinessException("Selected user must be an active coordinator.");
        }
        return coordinator;
    }
}
