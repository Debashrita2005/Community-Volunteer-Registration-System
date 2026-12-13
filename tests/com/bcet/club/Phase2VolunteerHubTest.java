package com.bcet.club;

import com.bcet.club.entity.Event;
import com.bcet.club.entity.EventStatus;
import com.bcet.club.entity.Feedback;
import com.bcet.club.entity.User;
import com.bcet.club.repository.EventRepository;
import com.bcet.club.repository.FeedbackRepository;
import com.bcet.club.repository.UserRepository;
import com.bcet.club.service.FeedbackService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Phase2VolunteerHubTest {

    @Mock
    private FeedbackRepository feedbackRepository;
    @Mock
    private EventRepository eventRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private FeedbackService feedbackService;

    @Test
    void submitFeedbackRejectedWhenEventNotCompleted() {
        Event event = new Event();
        event.setId(1L);
        event.setStatus(EventStatus.UPCOMING);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class,
                () -> feedbackService.submitFeedback(1L, 10L, 5, "Great!"));
        verify(feedbackRepository, never()).save(any());
    }

    @Test
    void submitFeedbackRejectedWhenDuplicate() {
        Event event = new Event();
        event.setId(1L);
        event.setStatus(EventStatus.COMPLETED);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(feedbackRepository.existsByEventIdAndUserId(1L, 10L)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> feedbackService.submitFeedback(1L, 10L, 5, "Great!"));
        verify(feedbackRepository, never()).save(any());
    }

    @Test
    void submitFeedbackSucceedsForCompletedEvent() {
        Event event = new Event();
        event.setId(1L);
        event.setStatus(EventStatus.COMPLETED);
        User user = new User();
        user.setId(10L);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(feedbackRepository.existsByEventIdAndUserId(1L, 10L)).thenReturn(false);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(feedbackRepository.save(any(Feedback.class))).thenAnswer(inv -> inv.getArgument(0));

        Feedback saved = feedbackService.submitFeedback(1L, 10L, 5, "Well organized!");
        assertEquals(5, saved.getRating());
        assertEquals("Well organized!", saved.getComment());
    }
}
