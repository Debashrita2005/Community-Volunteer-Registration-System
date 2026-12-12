package com.bcet.club.controller;

import com.bcet.club.dto.EventFormDto;
import com.bcet.club.entity.EventCategory;
import com.bcet.club.entity.EventStatus;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.ClubService;
import com.bcet.club.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Club Head controller for managing events belonging strictly to the Club Head's assigned clubs.
 */
@Controller
@RequestMapping("/club-head/events")
@RequiredArgsConstructor
public class ClubHeadEventController {

    private final EventService eventService;
    private final ClubService clubService;

    @GetMapping
    public String listMyClubEvents(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("events", eventService.getEventsForClubHead(principal.getId()));
        model.addAttribute("managedClubs", clubService.getClubsManagedBy(principal.getId()));
        return "club-head/events/list";
    }

    @GetMapping("/new")
    public String newEventForm(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("eventForm", new EventFormDto());
        populateOptions(principal.getId(), model);
        model.addAttribute("isEdit", false);
        return "club-head/events/form";
    }

    @PostMapping
    public String createEvent(
            @Valid @ModelAttribute("eventForm") EventFormDto form,
            BindingResult bindingResult,
            @RequestParam(value = "posterFile", required = false) MultipartFile posterFile,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            populateOptions(principal.getId(), model);
            model.addAttribute("isEdit", false);
            return "club-head/events/form";
        }

        try {
            eventService.createEvent(form, posterFile, principal.getId(), false);
            redirectAttributes.addFlashAttribute("successMessage", "Club event created successfully.");
            return "redirect:/club-head/events";
        } catch (BusinessException ex) {
            bindingResult.reject("eventError", ex.getMessage());
            populateOptions(principal.getId(), model);
            model.addAttribute("isEdit", false);
            return "club-head/events/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editEventForm(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        model.addAttribute("eventForm", eventService.getEventFormById(id, principal.getId(), false));
        populateOptions(principal.getId(), model);
        model.addAttribute("isEdit", true);
        return "club-head/events/form";
    }

    @PostMapping("/{id}")
    public String updateEvent(
            @PathVariable Long id,
            @Valid @ModelAttribute("eventForm") EventFormDto form,
            BindingResult bindingResult,
            @RequestParam(value = "posterFile", required = false) MultipartFile posterFile,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        form.setId(id);
        if (bindingResult.hasErrors()) {
            populateOptions(principal.getId(), model);
            model.addAttribute("isEdit", true);
            return "club-head/events/form";
        }

        try {
            eventService.updateEvent(id, form, posterFile, principal.getId(), false);
            redirectAttributes.addFlashAttribute("successMessage", "Club event updated successfully.");
            return "redirect:/club-head/events";
        } catch (BusinessException ex) {
            bindingResult.reject("eventError", ex.getMessage());
            populateOptions(principal.getId(), model);
            model.addAttribute("isEdit", true);
            return "club-head/events/form";
        }
    }

    @PostMapping("/{id}/cancel")
    public String cancelEvent(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            eventService.cancelEvent(id, principal.getId(), false);
            redirectAttributes.addFlashAttribute("successMessage", "Club event cancelled.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/club-head/events";
    }

    @PostMapping("/{id}/delete")
    public String deleteEvent(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            eventService.deleteEvent(id, principal.getId(), false);
            redirectAttributes.addFlashAttribute("successMessage", "Club event deleted.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/club-head/events";
    }

    private void populateOptions(Long clubHeadId, Model model) {
        model.addAttribute("clubs", clubService.getClubsManagedBy(clubHeadId));
        model.addAttribute("categories", EventCategory.values());
        model.addAttribute("statuses", EventStatus.values());
    }
}
