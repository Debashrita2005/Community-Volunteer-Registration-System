package com.bcet.club.controller;

import com.bcet.club.dto.EventSearchCriteria;
import com.bcet.club.dto.EventSummaryDto;
import com.bcet.club.entity.EventCategory;
import com.bcet.club.entity.Role;
import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.ClubService;
import com.bcet.club.service.EventService;
import com.bcet.club.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/**
 * Public/student event discovery with club, category, date range, availability, and keyword search.
 */
@Controller
@RequestMapping("/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final ClubService clubService;
    private final RegistrationService registrationService;

    @GetMapping
    public String listEvents(
            @ModelAttribute("criteria") EventSearchCriteria criteria,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "6") int size,
            Model model) {

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "dateFrom", "startTime"));

        Page<EventSummaryDto> eventPage = eventService.searchPublicEvents(criteria, pageable);
        model.addAttribute("eventPage", eventPage);
        model.addAttribute("clubs", clubService.getActiveClubs());
        model.addAttribute("categories", EventCategory.values());
        return "events/list";
    }

    @GetMapping("/{id}")
    public String eventDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        EventSummaryDto event = eventService.getEventSummary(id);
        model.addAttribute("event", event);

        if (principal != null && principal.getRole() == Role.STUDENT) {
            registrationService.findStudentRegistration(principal.getId(), id)
                    .ifPresent(reg -> model.addAttribute("studentRegistration", reg));
        }

        return "events/detail";
    }
}
