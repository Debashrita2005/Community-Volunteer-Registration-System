package com.community.volunteer.service;

import com.community.volunteer.dto.EventFormDto;
import com.community.volunteer.dto.EventSearchCriteria;
import com.community.volunteer.dto.EventSummaryDto;
import com.community.volunteer.entity.Event;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Service interface for Event CRUD, search/filtering, and slot availability.
 */
public interface EventService {

    Page<EventSummaryDto> searchEvents(EventSearchCriteria criteria, Pageable pageable);

    Event getEventById(Long id);

    EventSummaryDto getEventSummary(Long id);

    EventFormDto getEventFormById(Long id);

    Event createEvent(EventFormDto dto);

    Event updateEvent(Long id, EventFormDto dto);

    void cancelEvent(Long id);

    void deleteEvent(Long id);

    long getActiveRegistrationCount(Long eventId);
}
