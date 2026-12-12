package com.community.volunteer.controller;

import com.community.volunteer.security.CustomUserDetails;
import com.community.volunteer.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Exposes global UI attributes (such as the unread notification badge count) to all views.
 */
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAttributesAdvice {

    private final NotificationService notificationService;

    @ModelAttribute("unreadNotificationCount")
    public long unreadNotificationCount(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails principal) {
            return notificationService.getUnreadCount(principal.getId());
        }
        return 0L;
    }
}
