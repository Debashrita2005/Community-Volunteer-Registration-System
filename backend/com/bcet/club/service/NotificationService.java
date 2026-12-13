package com.bcet.club.service;

import com.bcet.club.dto.NotificationViewDto;
import com.bcet.club.entity.Notification;
import com.bcet.club.entity.NotificationType;
import com.bcet.club.entity.User;

import java.util.List;

/**
 * Service contract for persistent in-app notifications, optional email dispatch,
 * and scheduled 24-hour event reminders.
 */
public interface NotificationService {

    Notification notifyUser(User user, String message, NotificationType type);

    void notifyOnce(User user, String message, NotificationType type);

    List<NotificationViewDto> getUserNotifications(Long userId);

    long countUnread(Long userId);

    void markAsRead(Long notificationId, Long userId);

    void markAllAsRead(Long userId);

    int sendUpcomingEventReminders();
}
