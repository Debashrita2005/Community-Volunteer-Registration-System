package com.bcet.club.controller;

import com.bcet.club.dto.EventFormDto;
import com.bcet.club.dto.RegistrationViewDto;
import com.bcet.club.entity.EventCategory;
import com.bcet.club.entity.EventStatus;
import com.bcet.club.entity.RegistrationStatus;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.CertificateService;
import com.bcet.club.service.ClubService;
import com.bcet.club.service.EventOperationsService;
import com.bcet.club.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Super Admin controller for managing events across all BCET clubs.
 */
@Controller
@RequestMapping("/admin/events")
@RequiredArgsConstructor
public class AdminEventController {

    private final EventService eventService;
    private final ClubService clubService;
    private final EventOperationsService operationsService;
    private final CertificateService certificateService;

    @GetMapping
    public String listEvents(Model model) {
        model.addAttribute("events", eventService.getAllEventsForAdmin());
        return "admin/events/list";
    }

    @GetMapping("/host")
    public String hostEventForm(Model model) {
        if (!model.containsAttribute("eventForm")) {
            EventFormDto dto = new EventFormDto();
            dto.setAutoApprove(true);
            model.addAttribute("eventForm", dto);
        }
        model.addAttribute("clubs", clubService.getActiveClubs());
        return "admin/events/host";
    }

    @PostMapping("/host")
    public String submitHostEvent(
            @Valid @ModelAttribute("eventForm") EventFormDto form,
            BindingResult bindingResult,
            @RequestParam(value = "posterFile", required = false) MultipartFile posterFile,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("clubs", clubService.getActiveClubs());
            return "admin/events/host";
        }

        try {
            eventService.createEvent(form, posterFile, principal.getId(), true);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Event hosted successfully and is now visible under its club!");
            return "redirect:/admin/events";
        } catch (BusinessException ex) {
            bindingResult.reject("eventError", ex.getMessage());
            model.addAttribute("clubs", clubService.getActiveClubs());
            return "admin/events/host";
        }
    }

    @GetMapping("/new")
    public String newEventForm(Model model) {
        return hostEventForm(model);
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
            populateOptions(model);
            model.addAttribute("isEdit", false);
            return "admin/events/form";
        }

        try {
            eventService.createEvent(form, posterFile, principal.getId(), true);
            redirectAttributes.addFlashAttribute("successMessage", "Event created successfully.");
            return "redirect:/admin/events";
        } catch (BusinessException ex) {
            bindingResult.reject("eventError", ex.getMessage());
            populateOptions(model);
            model.addAttribute("isEdit", false);
            return "admin/events/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editEventForm(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        model.addAttribute("eventForm", eventService.getEventFormById(id, principal.getId(), true));
        populateOptions(model);
        model.addAttribute("isEdit", true);
        return "admin/events/form";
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
            populateOptions(model);
            model.addAttribute("isEdit", true);
            return "admin/events/form";
        }

        try {
            eventService.updateEvent(id, form, posterFile, principal.getId(), true);
            redirectAttributes.addFlashAttribute("successMessage", "Event updated successfully.");
            return "redirect:/admin/events";
        } catch (BusinessException ex) {
            bindingResult.reject("eventError", ex.getMessage());
            populateOptions(model);
            model.addAttribute("isEdit", true);
            return "admin/events/form";
        }
    }

    @GetMapping("/{id}/complete")
    public String completeEventGet(@PathVariable Long id) {
        return "redirect:/admin/events/" + id + "/registrations";
    }

    @PostMapping("/{id}/complete")
    public String completeEvent(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.completeEvent(id, principal.getId(), true);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Event marked as Completed and eligible certificates published.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/events";
    }

    @PostMapping("/{id}/publish-certificates")
    public String publishCertificates(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            int count = certificateService.publishCertificatesForEvent(id, principal.getId(), true);
            redirectAttributes.addFlashAttribute("successMessage",
                    count > 0 ? count + " certificate(s) published."
                              : "All eligible present students already have certificates.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/events";
    }

    @PostMapping("/{id}/cancel")
    public String cancelEvent(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            eventService.cancelEvent(id, principal.getId(), true);
            redirectAttributes.addFlashAttribute("successMessage", "Event cancelled.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/events";
    }

    @PostMapping("/{id}/delete")
    public String deleteEvent(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            eventService.deleteEvent(id, principal.getId(), true);
            redirectAttributes.addFlashAttribute("successMessage", "Event deleted.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/events";
    }

    @GetMapping("/{id}/registrations")
    public String viewEventRegistrations(
            @PathVariable Long id,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) RegistrationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Page<RegistrationViewDto> registrationsPage = operationsService.searchRegistrationsForEvent(
                id, keyword, status, PageRequest.of(safePage, safeSize), principal.getId(), true);

        model.addAttribute("event", eventService.getEventSummary(id));
        model.addAttribute("registrationsPage", registrationsPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("statuses", RegistrationStatus.values());
        model.addAttribute("csvUrl", "/admin/events/" + id + "/registrations.csv");
        model.addAttribute("backUrl", "/admin/events");
        return "admin/events/registrations";
    }

    @GetMapping("/{id}/registrations.csv")
    public ResponseEntity<byte[]> downloadEventRegistrationsCsv(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        byte[] csv = operationsService.exportEventRegistrationsCsvBytes(id, principal.getId(), true);
        String filename = operationsService.buildEventRegistrationsCsvFilename(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }

    @PostMapping("/{id}/registrations/{regId}/attendance")
    public String markSingleAttendance(
            @PathVariable Long id,
            @PathVariable Long regId,
            @RequestParam boolean present,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.markAttendance(id, principal.getId(), true, regId, present);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Attendance marked as " + (present ? "Present" : "Absent") + ".");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/events/" + id + "/registrations";
    }

    @PostMapping("/{id}/complete-and-issue")
    public String completeAndIssueCertificates(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.completeEvent(id, principal.getId(), true);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Event marked COMPLETED and certificates issued to all present volunteers.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/events/" + id + "/registrations";
    }

    private void populateOptions(Model model) {
        model.addAttribute("clubs", clubService.getActiveClubs());
        model.addAttribute("categories", EventCategory.values());
        model.addAttribute("statuses", EventStatus.values());
    }
}
