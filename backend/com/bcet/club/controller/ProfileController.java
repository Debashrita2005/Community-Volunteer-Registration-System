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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Allows authenticated users to manage their BCET profile and change their password.
 */
@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserService userService;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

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
            @RequestParam(value = "profilePic", required = false) MultipartFile profilePic,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (profilePic != null && !profilePic.isEmpty()) {
            String original = profilePic.getOriginalFilename() != null ? profilePic.getOriginalFilename().toLowerCase() : "";
            String contentType = profilePic.getContentType() != null ? profilePic.getContentType().toLowerCase() : "";
            boolean validExt = original.endsWith(".jpg") || original.endsWith(".jpeg");
            boolean validMime = contentType.equals("image/jpeg") || contentType.equals("image/jpg");
            if (!validExt || !validMime) {
                bindingResult.reject("profilePic.invalid", "Profile picture must be in JPG or JPEG format only.");
            }
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("user", userService.findById(principal.getId()));
            model.addAttribute("passwordRequest", new ChangePasswordRequest());
            model.addAttribute("departments", Department.values());
            return "profile/index";
        }

        User updated = userService.updateProfile(principal.getId(), profileDto);
        if (profilePic != null && !profilePic.isEmpty()) {
            try {
                Path dir = Paths.get(uploadDir, "profiles").toAbsolutePath().normalize();
                Files.createDirectories(dir);
                String filename = UUID.randomUUID() + ".jpg";
                profilePic.transferTo(dir.resolve(filename));
                updated.setProfileImagePath("/uploads/profiles/" + filename);
                updated = userService.save(updated);
            } catch (IOException ex) {
                redirectAttributes.addFlashAttribute("errorMessage", "Could not save profile picture.");
                return "redirect:/profile";
            }
        }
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
