package com.bcet.club.controller;

import com.bcet.club.entity.RegistrationStatus;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.EventOperationsService;
import com.bcet.club.util.CsvExportHelper;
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
 * Super Admin controller for reviewing and approving/rejecting registrations across all clubs.
 */
@Controller
@RequestMapping("/admin/registrations")
@RequiredArgsConstructor
public class AdminRegistrationController {

    private final EventOperationsService operationsService;
    private final CsvExportHelper csvExportHelper;

    @GetMapping
    public String listRegistrations(@RequestParam(required = false) RegistrationStatus status, Model model) {
        model.addAttribute("registrations", operationsService.getAllRegistrationsForAdmin(status));
        model.addAttribute("selectedStatus", status);
        model.addAttribute("statuses", RegistrationStatus.values());
        return "admin/registrations/list";
    }

    @GetMapping("/export.csv")
    public ResponseEntity<byte[]> exportAllRegistrationsCsv() {
        byte[] csv = operationsService.exportAllRegistrationsCsvBytes();
        String filename = csvExportHelper.buildAllRegistrationsFilename();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }

    @PostMapping("/{id}/approve")
    public String approve(
            @PathVariable Long id,
            @RequestParam(required = false) RegistrationStatus status,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.approveRegistration(id, principal.getId(), true);
            redirectAttributes.addFlashAttribute("successMessage", "Registration approved.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return status != null ? "redirect:/admin/registrations?status=" + status.name() : "redirect:/admin/registrations";
    }

    @PostMapping("/{id}/reject")
    public String reject(
            @PathVariable Long id,
            @RequestParam(required = false) RegistrationStatus status,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.rejectRegistration(id, principal.getId(), true);
            redirectAttributes.addFlashAttribute("successMessage", "Registration rejected.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return status != null ? "redirect:/admin/registrations?status=" + status.name() : "redirect:/admin/registrations";
    }
}
