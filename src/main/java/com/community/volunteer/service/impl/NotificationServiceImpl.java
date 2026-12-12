package com.community.volunteer.service.impl;

import com.community.volunteer.dto.NotificationViewDto;
import com.community.volunteer.entity.*;
import com.community.volunteer.exception.ResourceNotFoundException;
import com.community.volunteer.exception.UnauthorizedAccessException;
import com.community.volunteer.repository.EventRepository;
import com.community.volunteer.repository.NotificationRepository;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Implementation of NotificationService handling persistent in-app alerts,
 * optional SMTP emails, and scheduled upcoming-event reminders.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${spring.mail.username:noreply@volunteerhub.local}")
    private String fromAddress;

    @Override
    @Transactional
    public void notifyUser(User user, String message, NotificationType type, String emailSubject) {
        Notification notification = Notification.builder()
                .user(user)
                .message(message)
                .type(type)
                .read(false)
                .build();
        notificationRepository.save(notification);

        if (mailEnabled) {
            sendOptionalEmail(user.getEmail(), emailSubject, message);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationViewDto> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(NotificationViewDto::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Override
    @Transactional
    public void markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));
        if (!notification.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException("You cannot modify another user's notification.");
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> notifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        notifications.stream()
                .filter(n -> !n.isRead())
                .forEach(n -> n.setRead(true));
        notificationRepository.saveAll(notifications);
    }

    @Override
    @Transactional
    public int sendUpcomingEventReminders() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        List<Event> tomorrowEvents = eventRepository.findByDateAndStatus(tomorrow, EventStatus.UPCOMING);
        int sentCount = 0;

        for (Event event : tomorrowEvents) {
            List<Registration> approvedRegs =
                    registrationRepository.findByEventIdAndStatus(event.getId(), RegistrationStatus.APPROVED);

            String message = String.format(
                    "Reminder: '%s' is scheduled for tomorrow (%s at %s) at %s.",
                    event.getName(), event.getDate(), event.getStartTime(), event.getLocation());

            for (Registration reg : approvedRegs) {
                User volunteer = reg.getVolunteer();
                boolean alreadySent = notificationRepository.existsByUserIdAndTypeAndMessage(
                        volunteer.getId(), NotificationType.EVENT_REMINDER, message);
                if (!alreadySent) {
                    notifyUser(volunteer, message, NotificationType.EVENT_REMINDER,
                            "Upcoming Volunteer Event Reminder: " + event.getName());
                    sentCount++;
                }
            }
        }
        return sentCount;
    }

    private void sendOptionalEmail(String to, String subject, String body) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(fromAddress);
            msg.setTo(to);
            msg.setSubject(subject != null ? subject : "VolunteerHub Notification");
            msg.setText(body);
            sender.send(msg);
        } catch (Exception ex) {
            log.warn("Failed to send email notification to {}: {}", to, ex.getMessage());
        }
    }
}
