package com.bcet.club.controller;

import com.bcet.club.entity.User;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.DashboardReportService;
import com.bcet.club.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Super Admin controller for viewing, activating, and deactivating BCET student accounts.
 */
@Controller
@RequestMapping("/admin/students")
@RequiredArgsConstructor
public class AdminStudentController {

    private final DashboardReportService reportService;
    private final UserService userService;

    @GetMapping
    public String listStudents(Model model) {
        model.addAttribute("students", reportService.getStudentParticipationReport());
        return "admin/students";
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleActive(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            User updated = userService.toggleUserActive(id, principal.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Student \"" + updated.getName() + "\" is now " + (updated.isActive() ? "Active." : "Deactivated."));
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/students";
    }
}
