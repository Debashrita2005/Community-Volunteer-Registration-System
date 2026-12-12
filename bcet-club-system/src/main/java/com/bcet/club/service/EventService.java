package com.bcet.club.service;

import com.bcet.club.dto.EventFormDto;
import com.bcet.club.dto.EventSearchCriteria;
import com.bcet.club.dto.EventSummaryDto;
import com.bcet.club.entity.Event;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Service interface for club event CRUD, discovery search/filtering, and ownership checks.
 */
public interface EventService {

    Page<EventSummaryDto> searchPublicEvents(EventSearchCriteria criteria, Pageable pageable);

    Page<EventSummaryDto> searchClubEvents(Long clubId, EventSearchCriteria criteria, Pageable pageable);

    List<EventSummaryDto> getAllEventsForAdmin();

    List<EventSummaryDto> getEventsForClubHead(Long clubHeadUserId);

    List<EventSummaryDto> getPublicEventsForClub(Long clubId);

    List<EventSummaryDto> getUpcomingPublicEvents();

    EventSummaryDto getEventSummary(Long id);

    EventFormDto getEventFormById(Long id, Long actorUserId, boolean isSuperAdmin);

    Event createEvent(EventFormDto dto, MultipartFile posterFile, Long actorUserId, boolean isSuperAdmin);

    Event updateEvent(Long id, EventFormDto dto, MultipartFile posterFile, Long actorUserId, boolean isSuperAdmin);

    void cancelEvent(Long id, Long actorUserId, boolean isSuperAdmin);

    void deleteEvent(Long id, Long actorUserId, boolean isSuperAdmin);
}
