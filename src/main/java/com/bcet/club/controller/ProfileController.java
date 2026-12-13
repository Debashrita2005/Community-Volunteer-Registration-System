package com.bcet.club.controller;

import com.bcet.club.dto.ChangePasswordRequest;
import com.bcet.club.dto.UserProfileDto;
import com.bcet.club.entity.Department;
import com.bcet.club.entity.User;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Allows authenticated users to manage their BCET profile and change their password.
 */
@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserService userService;

    @GetMapping
    public String viewProfile(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.findById(principal.getId());
        UserProfileDto profileDto = toProfileDto(user);

        model.addAttribute("user", user);
        model.addAttribute("profileDto", profileDto);
        model.addAttribute("passwordRequest", new ChangePasswordRequest());
        model.addAttribute("departments", Department.values());
        return "profile/index";
    }

    @PostMapping("/update")
    public String updateProfile(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("profileDto") UserProfileDto profileDto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("user", userService.findById(principal.getId()));
            model.addAttribute("passwordRequest", new ChangePasswordRequest());
            model.addAttribute("departments", Department.values());
            return "profile/index";
        }

        User updated = userService.updateProfile(principal.getId(), profileDto);
        CustomUserDetails refreshed = new CustomUserDetails(updated);
        var currentAuth = SecurityContextHolder.getContext().getAuthentication();
        if (currentAuth != null) {
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(refreshed, currentAuth.getCredentials(), refreshed.getAuthorities()));
        }

        redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully.");
        return "redirect:/profile";
    }

    @PostMapping("/password")
    public String changePassword(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("passwordRequest") ChangePasswordRequest passwordRequest,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            User user = userService.findById(principal.getId());
            model.addAttribute("user", user);
            model.addAttribute("profileDto", toProfileDto(user));
            model.addAttribute("departments", Department.values());
            return "profile/index";
        }

        try {
            userService.changePassword(principal.getId(), passwordRequest);
            redirectAttributes.addFlashAttribute("successMessage", "Password changed successfully.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/profile";
    }

    private UserProfileDto toProfileDto(User user) {
        UserProfileDto dto = new UserProfileDto();
        dto.setName(user.getName());
        dto.setPhone(user.getPhone());
        dto.setDepartment(user.getDepartment());
        dto.setYear(user.getYear());
        dto.setSection(user.getSection());
        return dto;
    }
}
