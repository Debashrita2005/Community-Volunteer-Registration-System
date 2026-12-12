package com.community.volunteer.controller;

import com.community.volunteer.dto.CoordinatorCreateRequest;
import com.community.volunteer.entity.Role;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.exception.DuplicateResourceException;
import com.community.volunteer.security.CustomUserDetails;
import com.community.volunteer.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Admin controller for managing volunteers and coordinators (viewing, activating/deactivating, adding coordinators).
 */
@Controller
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminService adminService;

    @GetMapping
    public String listUsers(@RequestParam(required = false) Role role, Model model) {
        model.addAttribute("users", adminService.listUsers(role));
        model.addAttribute("selectedRole", role);
        model.addAttribute("roles", Role.values());
        return "admin/users/list";
    }

    @GetMapping("/coordinators/new")
    public String newCoordinatorForm(Model model) {
        model.addAttribute("coordinatorForm", new CoordinatorCreateRequest());
        return "admin/users/coordinator-form";
    }

    @PostMapping("/coordinators")
    public String createCoordinator(
            @Valid @ModelAttribute("coordinatorForm") CoordinatorCreateRequest form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "admin/users/coordinator-form";
        }

        try {
            adminService.createCoordinator(form);
            redirectAttributes.addFlashAttribute("successMessage", "Coordinator account created successfully.");
            return "redirect:/admin/users?role=COORDINATOR";
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue("email", "error.email", ex.getMessage());
            return "admin/users/coordinator-form";
        }
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleActive(
            @PathVariable Long id,
            @RequestParam(required = false) Role role,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            adminService.toggleUserActive(id, principal.getId());
            redirectAttributes.addFlashAttribute("successMessage", "User account status updated.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return role != null ? "redirect:/admin/users?role=" + role.name() : "redirect:/admin/users";
    }
}
