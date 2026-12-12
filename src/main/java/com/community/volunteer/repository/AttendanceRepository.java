package com.community.volunteer.repository;

import com.community.volunteer.entity.Attendance;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByRegistrationId(Long registrationId);

    @EntityGraph(attributePaths = {"registration", "registration.event", "markedBy"})
    List<Attendance> findByRegistrationVolunteerIdOrderByMarkedAtDesc(Long volunteerId);

    List<Attendance> findByRegistrationEventId(Long eventId);

    @Query("""
        SELECT COALESCE(SUM(a.hoursCompleted), 0.0)
        FROM Attendance a
        WHERE a.registration.volunteer.id = :volunteerId
          AND a.present = true
          AND a.registration.event.status = com.community.volunteer.entity.EventStatus.COMPLETED
        """)
    Double sumCompletedHoursByVolunteerId(@Param("volunteerId") Long volunteerId);

    @Query("""
        SELECT COALESCE(SUM(a.hoursCompleted), 0.0)
        FROM Attendance a
        WHERE a.present = true
          AND a.registration.event.status = com.community.volunteer.entity.EventStatus.COMPLETED
        """)
    Double sumAllCompletedHours();
}
