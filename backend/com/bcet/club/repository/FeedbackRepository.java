package com.bcet.club.repository;

import com.bcet.club.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    List<Feedback> findByEventIdOrderByCreatedAtDesc(Long eventId);
    boolean existsByEventIdAndUserId(Long eventId, Long userId);
}
