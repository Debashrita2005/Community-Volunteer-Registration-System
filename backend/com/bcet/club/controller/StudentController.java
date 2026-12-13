package com.bcet.club.controller;

import com.bcet.club.entity.Registration;
import com.bcet.club.entity.RegistrationStatus;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.DuplicateResourceException;
import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.EventOperationsService;
import com.bcet.club.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Handles BCET student dashboard, event registration, and registration cancellation.
 */
@Controller
@RequestMapping("/student")
@RequiredArgsConstructor
public class StudentController {

    private final RegistrationService registrationService;
    private final EventOperationsService operationsService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("dashboard", registrationService.getStudentDashboard(principal.getId()));
        return "student/dashboard";
    }

    @PostMapping("/events/{eventId}/register")
    public String registerForEvent(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            Registration reg = registrationService.registerStudentForEvent(principal.getId(), eventId);
            String msg = reg.getStatus() == RegistrationStatus.APPROVED
                    ? "Registration confirmed! You are automatically approved for this event."
                    : "Registration submitted! Status: Pending Club Head approval.";
            redirectAttributes.addFlashAttribute("successMessage", msg);
        } catch (DuplicateResourceException | BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "Unable to complete registration: " + ex.getMessage());
        }
        return "redirect:/events/" + eventId;
    }

    @GetMapping("/checkin")
    public String qrCheckIn(
            @RequestParam Long eventId,
            @RequestParam String token,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.checkInByQrToken(principal.getId(), eventId, token);
            redirectAttributes.addFlashAttribute("successMessage", "QR check-in confirmed! You are marked Present.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/events/" + eventId;
    }

    @PostMapping("/registrations/{registrationId}/cancel")
    public String cancelRegistration(
            @PathVariable Long registrationId,
            @RequestParam(required = false) Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            registrationService.cancelRegistration(principal.getId(), registrationId);
            redirectAttributes.addFlashAttribute("successMessage", "Your registration has been cancelled.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return eventId != null ? "redirect:/events/" + eventId : "redirect:/student/dashboard";
    }
}
