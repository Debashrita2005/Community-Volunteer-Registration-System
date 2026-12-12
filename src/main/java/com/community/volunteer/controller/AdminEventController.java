package com.community.volunteer.controller;

import com.community.volunteer.dto.EventFormDto;
import com.community.volunteer.dto.EventSearchCriteria;
import com.community.volunteer.dto.EventSummaryDto;
import com.community.volunteer.entity.EventCategory;
import com.community.volunteer.entity.EventStatus;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.service.EventService;
import com.community.volunteer.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Admin controller for full event CRUD, coordinator assignment, cancellation, and deletion guards.
 */
@Controller
@RequestMapping("/admin/events")
@RequiredArgsConstructor
public class AdminEventController {

    private final EventService eventService;
    private final UserService userService;

    @GetMapping
    public String listAdminEvents(
            @ModelAttribute("criteria") EventSearchCriteria criteria,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        Page<EventSummaryDto> eventPage = eventService.searchEvents(
                criteria,
                PageRequest.of(Math.max(0, page), 10, Sort.by(Sort.Direction.DESC, "date", "startTime")));
        model.addAttribute("eventPage", eventPage);
        model.addAttribute("categories", EventCategory.values());
        model.addAttribute("statuses", EventStatus.values());
        return "admin/events/list";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("eventForm", new EventFormDto());
        populateFormOptions(model);
        model.addAttribute("isEdit", false);
        return "admin/events/form";
    }

    @PostMapping
    public String createEvent(
            @Valid @ModelAttribute("eventForm") EventFormDto formDto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            populateFormOptions(model);
            model.addAttribute("isEdit", false);
            return "admin/events/form";
        }

        try {
            eventService.createEvent(formDto);
            redirectAttributes.addFlashAttribute("successMessage", "Event created successfully.");
            return "redirect:/admin/events";
        } catch (BusinessException ex) {
            bindingResult.reject("eventError", ex.getMessage());
            populateFormOptions(model);
            model.addAttribute("isEdit", false);
            return "admin/events/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id, Model model) {
        model.addAttribute("eventForm", eventService.getEventFormById(id));
        populateFormOptions(model);
        model.addAttribute("isEdit", true);
        return "admin/events/form";
    }

    @PostMapping("/{id}")
    public String updateEvent(
            @PathVariable Long id,
            @Valid @ModelAttribute("eventForm") EventFormDto formDto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        formDto.setId(id);
        if (bindingResult.hasErrors()) {
            populateFormOptions(model);
            model.addAttribute("isEdit", true);
            return "admin/events/form";
        }

        try {
            eventService.updateEvent(id, formDto);
            redirectAttributes.addFlashAttribute("successMessage", "Event updated successfully.");
            return "redirect:/admin/events";
        } catch (BusinessException ex) {
            bindingResult.reject("eventError", ex.getMessage());
            populateFormOptions(model);
            model.addAttribute("isEdit", true);
            return "admin/events/form";
        }
    }

    @PostMapping("/{id}/cancel")
    public String cancelEvent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            eventService.cancelEvent(id);
            redirectAttributes.addFlashAttribute("successMessage", "Event has been cancelled.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/events";
    }

    @PostMapping("/{id}/delete")
    public String deleteEvent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            eventService.deleteEvent(id);
            redirectAttributes.addFlashAttribute("successMessage", "Event deleted successfully.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/events";
    }

    private void populateFormOptions(Model model) {
        model.addAttribute("categories", EventCategory.values());
        model.addAttribute("statuses", EventStatus.values());
        model.addAttribute("coordinators", userService.findActiveCoordinators());
    }
}
