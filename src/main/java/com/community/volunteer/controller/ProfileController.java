package com.community.volunteer.controller;

import com.community.volunteer.dto.ChangePasswordRequest;
import com.community.volunteer.dto.UserProfileDto;
import com.community.volunteer.entity.User;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.security.CustomUserDetails;
import com.community.volunteer.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Allows any authenticated user to view/edit their profile and change their password.
 */
@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserService userService;

    @GetMapping
    public String viewProfile(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.findById(principal.getId());
        UserProfileDto profileDto = new UserProfileDto();
        profileDto.setName(user.getName());
        profileDto.setPhone(user.getPhone());
        profileDto.setAddress(user.getAddress());

        model.addAttribute("user", user);
        model.addAttribute("profileDto", profileDto);
        model.addAttribute("passwordRequest", new ChangePasswordRequest());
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
            UserProfileDto profileDto = new UserProfileDto();
            profileDto.setName(user.getName());
            profileDto.setPhone(user.getPhone());
            profileDto.setAddress(user.getAddress());
            model.addAttribute("user", user);
            model.addAttribute("profileDto", profileDto);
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
}
