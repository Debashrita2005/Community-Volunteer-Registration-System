package com.bcet.club.repository;

import com.bcet.club.entity.Attendance;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByRegistrationId(Long registrationId);

    @EntityGraph(attributePaths = {"registration", "registration.event", "registration.event.club", "markedBy"})
    List<Attendance> findByRegistrationStudentIdOrderByMarkedAtDesc(Long studentId);

    long countByPresentTrue();
}
