package com.community.volunteer.controller;

import com.community.volunteer.dto.CertificateViewDto;
import com.community.volunteer.dto.VolunteerDashboardDto;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.exception.DuplicateResourceException;
import com.community.volunteer.exception.UnauthorizedAccessException;
import com.community.volunteer.security.CustomUserDetails;
import com.community.volunteer.service.CertificateService;
import com.community.volunteer.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Handles volunteer dashboard, event registration, registration cancellation, and certificates.
 */
@Controller
@RequestMapping("/volunteer")
@RequiredArgsConstructor
public class VolunteerController {

    private final RegistrationService registrationService;
    private final CertificateService certificateService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        VolunteerDashboardDto dashboard = registrationService.getVolunteerDashboard(principal.getId());
        model.addAttribute("dashboard", dashboard);
        return "volunteer/dashboard";
    }

    @GetMapping("/certificates")
    public String listCertificates(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("certificates", certificateService.getVolunteerCertificates(principal.getId()));
        return "volunteer/certificates";
    }

    @GetMapping("/certificates/{id}")
    public String viewCertificate(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        CertificateViewDto cert = certificateService.getCertificateForVolunteer(principal.getId(), id);
        model.addAttribute("certificate", cert);
        return "volunteer/certificate-view";
    }

    @GetMapping("/certificates/{id}/download")
    public ResponseEntity<byte[]> downloadCertificatePdf(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean inline,
            @AuthenticationPrincipal CustomUserDetails principal) {
        CertificateViewDto cert = certificateService.getCertificateForVolunteer(principal.getId(), id);
        byte[] pdf = certificateService.generateCertificatePdf(principal.getId(), id);
        String dispositionType = inline ? "inline" : "attachment";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        dispositionType + "; filename=\"" + cert.getCertificateNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/events/{eventId}/register")
    public String registerForEvent(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            registrationService.registerForEvent(principal.getId(), eventId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Registration submitted successfully! Current status: Pending approval.");
        } catch (DuplicateResourceException | BusinessException ex) {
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
        } catch (BusinessException | UnauthorizedAccessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        if (eventId != null) {
            return "redirect:/events/" + eventId;
        }
        return "redirect:/volunteer/dashboard";
    }
}
