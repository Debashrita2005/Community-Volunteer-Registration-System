package com.community.volunteer.controller;

import com.community.volunteer.dto.EventSearchCriteria;
import com.community.volunteer.dto.EventSummaryDto;
import com.community.volunteer.entity.EventCategory;
import com.community.volunteer.entity.EventStatus;
import com.community.volunteer.entity.Role;
import com.community.volunteer.security.CustomUserDetails;
import com.community.volunteer.service.EventService;
import com.community.volunteer.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Public event catalog supporting keyword search, multi-criteria filtering, and pagination.
 */
@Controller
@RequestMapping("/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final RegistrationService registrationService;

    @GetMapping
    public String listEvents(
            @ModelAttribute("criteria") EventSearchCriteria criteria,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "6") int size,
            Model model) {

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "date", "startTime"));

        Page<EventSummaryDto> eventPage = eventService.searchEvents(criteria, pageable);
        model.addAttribute("eventPage", eventPage);
        model.addAttribute("categories", EventCategory.values());
        model.addAttribute("statuses", EventStatus.values());
        return "events/list";
    }

    @GetMapping("/{id}")
    public String eventDetails(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        EventSummaryDto event = eventService.getEventSummary(id);
        model.addAttribute("event", event);

        if (principal != null && principal.getRole() == Role.VOLUNTEER) {
            registrationService.findVolunteerRegistrationForEvent(principal.getId(), id)
                    .ifPresent(reg -> model.addAttribute("volunteerRegistration", reg));
        }

        return "events/detail";
    }
}
