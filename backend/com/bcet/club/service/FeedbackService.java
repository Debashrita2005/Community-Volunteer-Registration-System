package com.bcet.club.service;

import com.bcet.club.entity.Event;
import com.bcet.club.entity.EventStatus;
import com.bcet.club.entity.Feedback;
import com.bcet.club.entity.User;
import com.bcet.club.exception.ResourceNotFoundException;
import com.bcet.club.repository.EventRepository;
import com.bcet.club.repository.FeedbackRepository;
import com.bcet.club.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    @Transactional
    public Feedback submitFeedback(Long eventId, Long userId, int rating, String comment) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        if (event.getStatus() != EventStatus.COMPLETED) {
            throw new IllegalStateException("Feedback can only be submitted after the event is completed.");
        }
        if (feedbackRepository.existsByEventIdAndUserId(eventId, userId)) {
            throw new IllegalStateException("You have already submitted feedback for this event.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Feedback feedback = Feedback.builder()
                .event(event)
                .user(user)
                .rating(rating)
                .comment(comment != null ? comment.trim() : null)
                .createdAt(LocalDateTime.now())
                .build();
        return feedbackRepository.save(feedback);
    }

    @Transactional(readOnly = true)
    public List<Feedback> getFeedbackForEvent(Long eventId) {
        return feedbackRepository.findByEventIdOrderByCreatedAtDesc(eventId);
    }
}
