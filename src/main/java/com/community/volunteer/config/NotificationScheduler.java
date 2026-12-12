package com.community.volunteer.config;

import com.community.volunteer.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job that sends reminders for approved volunteers 1 day before an upcoming event.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationScheduler {

    private final NotificationService notificationService;

    @Scheduled(cron = "${app.reminder.cron:0 0 8 * * *}")
    public void sendUpcomingEventReminders() {
        int sent = notificationService.sendUpcomingEventReminders();
        if (sent > 0) {
            log.info("Dispatched {} upcoming event reminder notifications.", sent);
        }
    }
}
