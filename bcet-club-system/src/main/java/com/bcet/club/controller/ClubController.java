package com.bcet.club.controller;

import com.bcet.club.dto.ClubSummaryDto;
import com.bcet.club.dto.EventSearchCriteria;
import com.bcet.club.dto.EventSummaryDto;
import com.bcet.club.exception.ResourceNotFoundException;
import com.bcet.club.service.ClubService;
import com.bcet.club.service.EventService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/**
 * Public club directory and per-club event listing with date, availability, and keyword filters.
 */
@Controller
@RequestMapping("/clubs")
@RequiredArgsConstructor
public class ClubController {

    private final ClubService clubService;
    private final EventService eventService;

    @GetMapping
    public String listClubs(Model model) {
        model.addAttribute("clubs", clubService.getActiveClubs());
        return "clubs/list";
    }

    @GetMapping("/{id}")
    public String clubDetail(
            @PathVariable Long id,
            @ModelAttribute("criteria") EventSearchCriteria criteria,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "6") int size,
            Model model) {
        ClubSummaryDto club = clubService.getClubSummary(id);
        if (!club.isActive()) {
            throw new ResourceNotFoundException("Club not found or currently inactive.");
        }
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Page<EventSummaryDto> eventPage = eventService.searchClubEvents(id, criteria, PageRequest.of(safePage, safeSize));

        model.addAttribute("club", club);
        model.addAttribute("eventPage", eventPage);
        model.addAttribute("events", eventPage.getContent());
        return "clubs/detail";
    }
}
