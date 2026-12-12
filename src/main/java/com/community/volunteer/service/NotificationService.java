package com.community.volunteer.service;

import com.community.volunteer.dto.NotificationViewDto;
import com.community.volunteer.entity.NotificationType;
import com.community.volunteer.entity.User;

import java.util.List;

/**
 * Service interface for creating, querying, and reading in-app (and optional email) notifications.
 */
public interface NotificationService {

    void notifyUser(User user, String message, NotificationType type, String emailSubject);

    List<NotificationViewDto> getUserNotifications(Long userId);

    long getUnreadCount(Long userId);

    void markAsRead(Long userId, Long notificationId);

    void markAllAsRead(Long userId);

    int sendUpcomingEventReminders();
}
