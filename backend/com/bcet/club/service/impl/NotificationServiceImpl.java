package com.bcet.club.service.impl;

import com.bcet.club.dto.NotificationViewDto;
import com.bcet.club.entity.*;
import com.bcet.club.exception.ResourceNotFoundException;
import com.bcet.club.exception.UnauthorizedAccessException;
import com.bcet.club.repository.EventRepository;
import com.bcet.club.repository.NotificationRepository;
import com.bcet.club.repository.RegistrationRepository;
import com.bcet.club.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Implementation of NotificationService handling in-app persistence,
 * optional SMTP delivery, and daily @Scheduled 24-hour event reminders.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final NotificationRepository notificationRepository;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${spring.mail.username:noreply@bcetdgp.ac.in}")
    private String mailFrom;

    @Override
    @Transactional
    public Notification notifyUser(User user, String message, NotificationType type) {
        if (user == null || message == null || message.isBlank()) {
            return null;
        }
        Notification notification = Notification.builder()
                .user(user)
                .message(truncate(message, 500))
                .type(type != null ? type : NotificationType.GENERAL)
                .read(false)
                .build();
        Notification saved = notificationRepository.save(notification);
        sendEmailIfEnabled(user, saved.getType().getDisplayName(), saved.getMessage());
        return saved;
    }

    @Override
    @Transactional
    public void notifyOnce(User user, String message, NotificationType type) {
        String clean = truncate(message, 500);
        NotificationType effectiveType = type != null ? type : NotificationType.GENERAL;
        if (!notificationRepository.existsByUserIdAndTypeAndMessage(user.getId(), effectiveType, clean)) {
            notifyUser(user, clean, effectiveType);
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
    public long countUnread(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Override
    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));
        if (!notification.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException("You cannot modify another user's notification.");
        }
        if (!notification.isRead()) {
            notification.setRead(true);
            notificationRepository.save(notification);
        }
    }

    @Override
    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> list = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        list.stream().filter(n -> !n.isRead()).forEach(n -> n.setRead(true));
        notificationRepository.saveAll(list);
    }

    @Override
    @Scheduled(cron = "${app.reminder.cron:0 0 8 * * *}")
    @Transactional
    public int sendUpcomingEventReminders() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        List<Event> upcomingTomorrow = eventRepository.findByDateFromAndStatus(tomorrow, EventStatus.UPCOMING);
        int sent = 0;

        for (Event event : upcomingTomorrow) {
            List<Registration> approved =
                    registrationRepository.findByEventIdAndStatus(event.getId(), RegistrationStatus.APPROVED);
            String msg = String.format(
                    "Reminder: \"%s\" by %s starts tomorrow (%s at %s, Venue: %s).",
                    event.getTitle(),
                    event.getClub().getName(),
                    event.getDateFrom().format(DATE_FMT),
                    event.getStartTime(),
                    event.getVenue());
            for (Registration reg : approved) {
                User student = reg.getStudent();
                String clean = truncate(msg, 500);
                if (!notificationRepository.existsByUserIdAndTypeAndMessage(
                        student.getId(), NotificationType.EVENT_REMINDER, clean)) {
                    notifyUser(student, clean, NotificationType.EVENT_REMINDER);
                    sent++;
                }
            }
        }
        if (sent > 0) {
            log.info("Dispatched {} upcoming-event reminder notifications for {}", sent, tomorrow);
        }
        return sent;
    }

    private void sendEmailIfEnabled(User recipient, String subjectSuffix, String body) {
        if (!mailEnabled) {
            return;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            return;
        }
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(mailFrom);
            mail.setTo(recipient.getEmail());
            mail.setSubject("[BCET Clubs] " + subjectSuffix);
            mail.setText(body);
            sender.send(mail);
        } catch (Exception ex) {
            log.warn("Failed to send notification email to {}: {}", recipient.getEmail(), ex.getMessage());
        }
    }

    private String truncate(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        return trimmed.length() <= maxLen ? trimmed : trimmed.substring(0, maxLen);
    }
}
