package com.community.volunteer.controller;

import com.community.volunteer.security.CustomUserDetails;
import com.community.volunteer.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller for viewing and marking in-app notifications as read.
 */
@Controller
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public String listNotifications(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("notifications", notificationService.getUserNotifications(principal.getId()));
        return "notifications/list";
    }

    @PostMapping("/{id}/read")
    public String markAsRead(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        notificationService.markAsRead(principal.getId(), id);
        return "redirect:/notifications";
    }

    @PostMapping("/read-all")
    public String markAllAsRead(
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        notificationService.markAllAsRead(principal.getId());
        redirectAttributes.addFlashAttribute("successMessage", "All notifications marked as read.");
        return "redirect:/notifications";
    }
}
