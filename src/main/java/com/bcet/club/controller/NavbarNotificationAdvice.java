package com.bcet.club.controller;

import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Exposes unread notification badge count to the shared Thymeleaf navbar across all views.
 */
@ControllerAdvice
@RequiredArgsConstructor
public class NavbarNotificationAdvice {

    private final NotificationService notificationService;

    @ModelAttribute("unreadNotificationCount")
    public long unreadNotificationCount(@AuthenticationPrincipal CustomUserDetails principal) {
        if (principal == null) {
            return 0L;
        }
        return notificationService.countUnread(principal.getId());
    }
}
