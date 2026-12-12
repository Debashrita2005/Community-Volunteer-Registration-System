package com.community.volunteer.controller;

import com.community.volunteer.dto.AttendanceBatchForm;
import com.community.volunteer.dto.CoordinatorEventUpdateDto;
import com.community.volunteer.dto.EventSummaryDto;
import com.community.volunteer.entity.EventStatus;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.security.CustomUserDetails;
import com.community.volunteer.service.CoordinatorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Controller for coordinator-assigned event management, progress status updates,
 * and volunteer attendance/hours recording.
 */
@Controller
@RequestMapping("/coordinator")
@RequiredArgsConstructor
public class CoordinatorController {

    private final CoordinatorService coordinatorService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        List<EventSummaryDto> events = coordinatorService.getAssignedEvents(principal.getId());
        long upcomingCount = events.stream().filter(e -> e.getStatus() == EventStatus.UPCOMING).count();
        long ongoingCount = events.stream().filter(e -> e.getStatus() == EventStatus.ONGOING).count();
        long completedCount = events.stream().filter(e -> e.getStatus() == EventStatus.COMPLETED).count();

        model.addAttribute("assignedEvents", events);
        model.addAttribute("upcomingCount", upcomingCount);
        model.addAttribute("ongoingCount", ongoingCount);
        model.addAttribute("completedCount", completedCount);
        return "coordinator/dashboard";
    }

    @GetMapping("/events/{eventId}")
    public String manageEvent(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {

        populateManageModel(principal.getId(), eventId, model);
        model.addAttribute("eventUpdateForm", coordinatorService.getEventUpdateForm(principal.getId(), eventId));
        return "coordinator/event-manage";
    }

    @PostMapping("/events/{eventId}/update")
    public String updateEvent(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("eventUpdateForm") CoordinatorEventUpdateDto form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            populateManageModel(principal.getId(), eventId, model);
            return "coordinator/event-manage";
        }

        try {
            coordinatorService.updateAssignedEvent(principal.getId(), eventId, form);
            redirectAttributes.addFlashAttribute("successMessage", "Event details and status updated.");
            return "redirect:/coordinator/events/" + eventId;
        } catch (BusinessException ex) {
            bindingResult.reject("updateError", ex.getMessage());
            populateManageModel(principal.getId(), eventId, model);
            return "coordinator/event-manage";
        }
    }

    @PostMapping("/events/{eventId}/complete")
    public String completeEvent(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            coordinatorService.completeEvent(principal.getId(), eventId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Event marked as Completed! Present volunteers' hours now count toward their totals.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/coordinator/events/" + eventId;
    }

    @PostMapping("/events/{eventId}/attendance")
    public String submitAttendance(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("attendanceForm") AttendanceBatchForm attendanceForm,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Invalid attendance hours entered. Hours must be between 0 and 24.");
            return "redirect:/coordinator/events/" + eventId;
        }
        try {
            coordinatorService.saveBatchAttendance(principal.getId(), eventId, attendanceForm);
            redirectAttributes.addFlashAttribute("successMessage", "Attendance and hours saved successfully.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/coordinator/events/" + eventId;
    }

    private void populateManageModel(Long coordinatorId, Long eventId, Model model) {
        model.addAttribute("event", coordinatorService.getAssignedEventDetail(coordinatorId, eventId));
        model.addAttribute("registrations", coordinatorService.getRegistrationsForAssignedEvent(coordinatorId, eventId));
        model.addAttribute("attendanceForm", coordinatorService.buildAttendanceForm(coordinatorId, eventId));
        model.addAttribute("statuses", EventStatus.values());
    }
}
