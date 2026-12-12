package com.bcet.club.service.impl;

import com.bcet.club.dto.EventFormDto;
import com.bcet.club.dto.EventSearchCriteria;
import com.bcet.club.dto.EventSummaryDto;
import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.ResourceNotFoundException;
import com.bcet.club.exception.UnauthorizedAccessException;
import com.bcet.club.repository.*;
import com.bcet.club.repository.specification.EventSpecification;
import com.bcet.club.service.EventService;
import com.bcet.club.service.NotificationService;
import com.bcet.club.util.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementation of EventService enforcing club ownership checks for Club Heads,
 * deadline/capacity validations, poster image uploads, and deletion safeguards.
 */
@Service
@RequiredArgsConstructor
public class EventServiceImpl implements EventService {

    private static final List<RegistrationStatus> ACTIVE_STATUSES =
            List.of(RegistrationStatus.PENDING, RegistrationStatus.APPROVED);

    private final EventRepository eventRepository;
    private final ClubRepository clubRepository;
    private final ClubMembershipRepository membershipRepository;
    private final RegistrationRepository registrationRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;

    @Override
    @Transactional(readOnly = true)
    public Page<EventSummaryDto> searchPublicEvents(EventSearchCriteria criteria, Pageable pageable) {
        Page<Event> page = eventRepository.findAll(EventSpecification.withPublicCriteria(criteria), pageable);
        if (page.isEmpty()) {
            return Page.empty(pageable);
        }
        List<Long> eventIds = page.getContent().stream().map(Event::getId).toList();
        Map<Long, Long> activeCounts = registrationRepository.countActiveByEventIds(eventIds, ACTIVE_STATUSES)
                .stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
        Set<Long> hasRegs = new HashSet<>(registrationRepository.findEventIdsWithAnyRegistration(eventIds));

        return page.map(ev -> EventSummaryDto.from(
                ev,
                activeCounts.getOrDefault(ev.getId(), 0L),
                hasRegs.contains(ev.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventSummaryDto> searchClubEvents(Long clubId, EventSearchCriteria criteria, Pageable pageable) {
        Club club = clubRepository.findById(clubId)
                .orElseThrow(() -> new ResourceNotFoundException("Club not found with id: " + clubId));
        if (!club.isActive()) {
            throw new ResourceNotFoundException("This club is currently inactive.");
        }

        List<Event> matching = eventRepository.findAll(EventSpecification.forClubEventsPage(clubId, criteria));
        Comparator<Event> order = Comparator
                .comparingInt((Event e) -> e.getStatus() == EventStatus.COMPLETED ? 1 : 0)
                .thenComparing(Event::getDateFrom)
                .thenComparing(Event::getStartTime);
        List<Event> sorted = matching.stream().sorted(order).toList();

        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), sorted.size());
        List<Event> slice = start >= sorted.size() ? List.of() : sorted.subList(start, end);
        List<EventSummaryDto> dtos = toSummaryList(slice);
        return new PageImpl<>(dtos, pageable, sorted.size());
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventSummaryDto> getAllEventsForAdmin() {
        List<Event> events = eventRepository.findAll(Sort.by(Sort.Direction.DESC, "dateFrom", "startTime"));
        return toSummaryList(events);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventSummaryDto> getEventsForClubHead(Long clubHeadUserId) {
        List<Long> clubIds = membershipRepository.findByUserIdAndPosition(clubHeadUserId, ClubPosition.CLUB_HEAD)
                .stream()
                .map(m -> m.getClub().getId())
                .toList();
        if (clubIds.isEmpty()) {
            return List.of();
        }
        return toSummaryList(eventRepository.findByClubIdInOrderByDateFromAscStartTimeAsc(clubIds));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventSummaryDto> getPublicEventsForClub(Long clubId) {
        Club club = clubRepository.findById(clubId)
                .orElseThrow(() -> new ResourceNotFoundException("Club not found with id: " + clubId));
        if (!club.isActive()) {
            throw new ResourceNotFoundException("This club is currently inactive.");
        }
        Comparator<Event> order = Comparator
                .comparingInt((Event e) -> e.getStatus() == EventStatus.COMPLETED ? 1 : 0)
                .thenComparing(Event::getDateFrom)
                .thenComparing(Event::getStartTime);
        List<Event> events = eventRepository.findByClubIdOrderByDateFromAscStartTimeAsc(clubId)
                .stream()
                .filter(e -> e.getStatus() != EventStatus.CANCELLED)
                .sorted(order)
                .toList();
        return toSummaryList(events);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventSummaryDto> getUpcomingPublicEvents() {
        List<Event> events = eventRepository
                .findByClubActiveTrueAndStatusAndDateToGreaterThanEqualOrderByDateFromAscStartTimeAsc(
                        EventStatus.UPCOMING, LocalDate.now());
        return toSummaryList(events);
    }

    @Override
    @Transactional(readOnly = true)
    public EventSummaryDto getEventSummary(Long id) {
        Event event = getEventEntity(id);
        long activeCount = registrationRepository.countByEventIdAndStatusIn(id, ACTIVE_STATUSES);
        boolean hasAny = registrationRepository.existsByEventId(id);
        return EventSummaryDto.from(event, activeCount, hasAny);
    }

    @Override
    @Transactional(readOnly = true)
    public EventFormDto getEventFormById(Long id, Long actorUserId, boolean isSuperAdmin) {
        Event event = getEventEntity(id);
        if (!isSuperAdmin) {
            enforceClubHeadOwnership(actorUserId, event.getClub().getId());
        }

        EventFormDto dto = new EventFormDto();
        dto.setId(event.getId());
        dto.setTitle(event.getTitle());
        dto.setDescription(event.getDescription());
        dto.setClubId(event.getClub().getId());
        dto.setCategory(event.getCategory());
        dto.setDateFrom(event.getDateFrom());
        dto.setDateTo(event.getDateTo());
        dto.setStartTime(event.getStartTime());
        dto.setEndTime(event.getEndTime());
        dto.setVenue(event.getVenue());
        dto.setMaxCapacity(event.getMaxCapacity());
        dto.setRegistrationDeadline(event.getRegistrationDeadline());
        dto.setExistingPosterPath(event.getPosterPath());
        dto.setStatus(event.getStatus());
        dto.setCertificateEnabled(event.isCertificateEnabled());
        dto.setAutoApprove(event.isAutoApprove());
        dto.setEventMode(event.getEventMode() != null ? event.getEventMode() : "OFFLINE");
        dto.setRegistrationLink(event.getRegistrationLink());
        return dto;
    }

    @Override
    @Transactional
    public Event createEvent(EventFormDto dto, MultipartFile posterFile, Long actorUserId, boolean isSuperAdmin) {
        validateSchedule(dto, true);
        if (!isSuperAdmin) {
            enforceClubHeadOwnership(actorUserId, dto.getClubId());
        }

        Club club = clubRepository.findById(dto.getClubId())
                .orElseThrow(() -> new ResourceNotFoundException("Club not found with id: " + dto.getClubId()));
        if (!club.isActive()) {
            throw new BusinessException("Cannot create an event for an inactive club.");
        }

        User creator = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + actorUserId));

        String posterPath = fileStorageService.storeImage(posterFile, "posters");
        LocalDateTime effectiveDeadline = dto.getRegistrationDeadline() != null
                ? dto.getRegistrationDeadline()
                : LocalDateTime.of(dto.getDateFrom(), dto.getStartTime());

        Event event = Event.builder()
                .title(dto.getTitle().trim())
                .description(dto.getDescription() != null ? dto.getDescription().trim() : "")
                .club(club)
                .category(dto.getCategory() != null ? dto.getCategory() : EventCategory.OTHER)
                .dateFrom(dto.getDateFrom())
                .dateTo(dto.getDateTo())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .venue(dto.getVenue().trim())
                .maxCapacity(dto.getMaxCapacity())
                .registrationDeadline(effectiveDeadline)
                .posterPath(posterPath)
                .status(dto.getStatus() != null ? dto.getStatus() : EventStatus.UPCOMING)
                .certificateEnabled(dto.isCertificateEnabled())
                .autoApprove(dto.isAutoApprove())
                .eventMode(dto.getEventMode() != null && !dto.getEventMode().isBlank() ? dto.getEventMode().trim().toUpperCase() : "OFFLINE")
                .registrationLink(dto.getRegistrationLink() != null && !dto.getRegistrationLink().isBlank() ? dto.getRegistrationLink().trim() : null)
                .qrCheckInToken(UUID.randomUUID().toString().replace("-", "").substring(0, 16))
                .createdBy(creator)
                .build();

        return eventRepository.save(event);
    }

    @Override
    @Transactional
    public Event updateEvent(Long id, EventFormDto dto, MultipartFile posterFile, Long actorUserId, boolean isSuperAdmin) {
        validateSchedule(dto, false);
        Event event = getEventEntity(id);

        if (!isSuperAdmin) {
            enforceClubHeadOwnership(actorUserId, event.getClub().getId());
            enforceClubHeadOwnership(actorUserId, dto.getClubId());
        }

        Club club = clubRepository.findById(dto.getClubId())
                .orElseThrow(() -> new ResourceNotFoundException("Club not found with id: " + dto.getClubId()));

        long activeCount = registrationRepository.countByEventIdAndStatusIn(id, ACTIVE_STATUSES);
        if (dto.getMaxCapacity() < activeCount) {
            throw new BusinessException("Capacity cannot be less than active registrations (" + activeCount + ").");
        }

        String uploadedPoster = fileStorageService.storeImage(posterFile, "posters");
        if (uploadedPoster != null) {
            event.setPosterPath(uploadedPoster);
        }

        boolean scheduleChanged = !event.getDateFrom().equals(dto.getDateFrom())
                || !event.getDateTo().equals(dto.getDateTo())
                || !event.getStartTime().equals(dto.getStartTime())
                || !event.getEndTime().equals(dto.getEndTime())
                || !event.getVenue().equals(dto.getVenue().trim());

        event.setTitle(dto.getTitle().trim());
        event.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : "");
        event.setClub(club);
        event.setCategory(dto.getCategory() != null ? dto.getCategory() : event.getCategory());
        event.setDateFrom(dto.getDateFrom());
        event.setDateTo(dto.getDateTo());
        event.setStartTime(dto.getStartTime());
        event.setEndTime(dto.getEndTime());
        event.setVenue(dto.getVenue().trim());
        event.setMaxCapacity(dto.getMaxCapacity());
        event.setRegistrationDeadline(dto.getRegistrationDeadline() != null
                ? dto.getRegistrationDeadline()
                : LocalDateTime.of(dto.getDateFrom(), dto.getStartTime()));
        event.setStatus(dto.getStatus() != null ? dto.getStatus() : event.getStatus());
        event.setCertificateEnabled(dto.isCertificateEnabled());
        event.setAutoApprove(dto.isAutoApprove());
        event.setEventMode(dto.getEventMode() != null && !dto.getEventMode().isBlank() ? dto.getEventMode().trim().toUpperCase() : "OFFLINE");
        event.setRegistrationLink(dto.getRegistrationLink() != null && !dto.getRegistrationLink().isBlank() ? dto.getRegistrationLink().trim() : null);

        Event saved = eventRepository.save(event);
        if (scheduleChanged && saved.getStatus() != EventStatus.CANCELLED) {
            notifyRegisteredStudents(
                    saved,
                    "Schedule update: \"" + saved.getTitle() + "\" is now on "
                            + saved.getDateFrom() + (saved.getDateFrom().equals(saved.getDateTo()) ? "" : " to " + saved.getDateTo())
                            + " (" + saved.getStartTime() + ") at " + saved.getVenue() + ".",
                    NotificationType.EVENT_RESCHEDULED);
        }
        return saved;
    }

    @Override
    @Transactional
    public void cancelEvent(Long id, Long actorUserId, boolean isSuperAdmin) {
        Event event = getEventEntity(id);
        if (!isSuperAdmin) {
            enforceClubHeadOwnership(actorUserId, event.getClub().getId());
        }
        if (event.getStatus() == EventStatus.COMPLETED) {
            throw new BusinessException("Completed events cannot be cancelled.");
        }
        event.setStatus(EventStatus.CANCELLED);
        eventRepository.save(event);
        notifyRegisteredStudents(
                event,
                "Event cancelled: \"" + event.getTitle() + "\" (" + event.getClub().getName() + ") has been cancelled.",
                NotificationType.EVENT_CANCELLED);
    }

    private void notifyRegisteredStudents(Event event, String message, NotificationType type) {
        List<Registration> regs = registrationRepository.findByEventIdOrderByRegisteredAtDesc(event.getId());
        for (Registration reg : regs) {
            if (reg.getStatus() == RegistrationStatus.PENDING || reg.getStatus() == RegistrationStatus.APPROVED) {
                notificationService.notifyUser(reg.getStudent(), message, type);
            }
        }
    }

    @Override
    @Transactional
    public void deleteEvent(Long id, Long actorUserId, boolean isSuperAdmin) {
        Event event = getEventEntity(id);
        if (!isSuperAdmin) {
            enforceClubHeadOwnership(actorUserId, event.getClub().getId());
        }
        if (registrationRepository.existsByEventId(id)) {
            throw new BusinessException("Events with registrations cannot be deleted. Cancel the event instead.");
        }
        eventRepository.delete(event);
    }

    private Event getEventEntity(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
    }

    private void enforceClubHeadOwnership(Long userId, Long clubId) {
        if (!membershipRepository.existsByUserIdAndClubIdAndPosition(userId, clubId, ClubPosition.CLUB_HEAD)) {
            throw new UnauthorizedAccessException("You can only manage events for clubs you head.");
        }
    }

    private void validateSchedule(EventFormDto dto, boolean isCreate) {
        if (isCreate && dto.getDateFrom() != null && dto.getDateFrom().isBefore(LocalDate.now())) {
            throw new BusinessException("From date cannot be in the past.");
        }
        if (dto.getDateFrom() != null && dto.getDateTo() != null
                && dto.getDateTo().isBefore(dto.getDateFrom())) {
            throw new BusinessException("To date must be the same as or after From date.");
        }
        if (dto.getStartTime() != null && dto.getEndTime() != null
                && !dto.getEndTime().isAfter(dto.getStartTime())) {
            throw new BusinessException("End time must be after start time.");
        }
        if (dto.getDateTo() != null && dto.getEndTime() != null && dto.getRegistrationDeadline() != null) {
            LocalDateTime eventEnd = LocalDateTime.of(dto.getDateTo(), dto.getEndTime());
            if (dto.getRegistrationDeadline().isAfter(eventEnd)) {
                throw new BusinessException("Registration deadline cannot be after the event ends.");
            }
        }
    }

    private List<EventSummaryDto> toSummaryList(List<Event> events) {
        if (events.isEmpty()) {
            return List.of();
        }
        List<Long> eventIds = events.stream().map(Event::getId).toList();
        Map<Long, Long> activeCounts = registrationRepository.countActiveByEventIds(eventIds, ACTIVE_STATUSES)
                .stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
        Set<Long> hasRegs = new HashSet<>(registrationRepository.findEventIdsWithAnyRegistration(eventIds));

        return events.stream()
                .map(ev -> EventSummaryDto.from(
                        ev,
                        activeCounts.getOrDefault(ev.getId(), 0L),
                        hasRegs.contains(ev.getId())))
                .toList();
    }
}
