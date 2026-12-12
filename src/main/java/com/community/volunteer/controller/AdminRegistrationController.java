package com.community.volunteer.controller;

import com.community.volunteer.entity.RegistrationStatus;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Admin controller for reviewing, approving, and rejecting volunteer event registrations.
 */
@Controller
@RequestMapping("/admin/registrations")
@RequiredArgsConstructor
public class AdminRegistrationController {

    private final AdminService adminService;

    @GetMapping
    public String listRegistrations(@RequestParam(required = false) RegistrationStatus status, Model model) {
        model.addAttribute("registrations", adminService.listRegistrations(status));
        model.addAttribute("selectedStatus", status);
        model.addAttribute("statuses", RegistrationStatus.values());
        return "admin/registrations/list";
    }

    @PostMapping("/{id}/approve")
    public String approve(
            @PathVariable Long id,
            @RequestParam(required = false) RegistrationStatus status,
            RedirectAttributes redirectAttributes) {
        try {
            adminService.approveRegistration(id);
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
            RedirectAttributes redirectAttributes) {
        try {
            adminService.rejectRegistration(id);
            redirectAttributes.addFlashAttribute("successMessage", "Registration rejected.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return status != null ? "redirect:/admin/registrations?status=" + status.name() : "redirect:/admin/registrations";
    }
}
