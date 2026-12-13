package com.bcet.club.controller;

import com.bcet.club.dto.ForgotPasswordRequest;
import com.bcet.club.dto.ResetPasswordRequest;
import com.bcet.club.dto.StudentRegisterRequest;
import com.bcet.club.entity.Department;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.DuplicateResourceException;
import com.bcet.club.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Handles student registration, login, forgot password, and token-based password reset.
 */
@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @GetMapping("/login")
    public String loginPage(Authentication authentication) {
        if (isAuthenticated(authentication)) {
            return "redirect:/";
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model, Authentication authentication) {
        if (isAuthenticated(authentication)) {
            return "redirect:/";
        }
        model.addAttribute("registerRequest", new StudentRegisterRequest());
        model.addAttribute("departments", Department.values());
        return "auth/register";
    }

    @PostMapping("/register")
    public String registerStudent(
            @Valid @ModelAttribute("registerRequest") StudentRegisterRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (!bindingResult.hasErrors() && !request.getPassword().equals(request.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "error.confirmPassword", "Passwords do not match");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("departments", Department.values());
            return "auth/register";
        }

        try {
            userService.registerStudent(request);
        } catch (DuplicateResourceException ex) {
            if (ex.getMessage().toLowerCase().contains("roll")) {
                bindingResult.rejectValue("rollNumber", "error.rollNumber", ex.getMessage());
            } else {
                bindingResult.rejectValue("email", "error.email", ex.getMessage());
            }
            model.addAttribute("departments", Department.values());
            return "auth/register";
        } catch (BusinessException ex) {
            bindingResult.reject("registrationError", ex.getMessage());
            model.addAttribute("departments", Department.values());
            return "auth/register";
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "Student account created! Please sign in with your email and password.");
        return "redirect:/login";
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage(Model model) {
        model.addAttribute("forgotRequest", new ForgotPasswordRequest());
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String handleForgotPassword(
            @Valid @ModelAttribute("forgotRequest") ForgotPasswordRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "auth/forgot-password";
        }

        userService.createPasswordResetToken(request.getEmail());
        redirectAttributes.addFlashAttribute("successMessage",
                "If an active account matches that email, a password reset link has been sent.");
        return "redirect:/login";
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam String token, Model model, RedirectAttributes redirectAttributes) {
        try {
            userService.validatePasswordResetToken(token);
            ResetPasswordRequest req = new ResetPasswordRequest();
            req.setToken(token);
            model.addAttribute("resetRequest", req);
            return "auth/reset-password";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/login";
        }
    }

    @PostMapping("/reset-password")
    public String handleResetPassword(
            @Valid @ModelAttribute("resetRequest") ResetPasswordRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "auth/reset-password";
        }

        try {
            userService.resetPassword(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Password reset successfully. You can now sign in with your new password.");
            return "redirect:/login";
        } catch (BusinessException ex) {
            bindingResult.reject("resetError", ex.getMessage());
            return "auth/reset-password";
        }
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
