package com.community.volunteer.repository;

import com.community.volunteer.entity.Registration;
import com.community.volunteer.entity.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    Optional<Registration> findByVolunteerIdAndEventId(Long volunteerId, Long eventId);

    boolean existsByVolunteerIdAndEventIdAndStatusIn(
            Long volunteerId, Long eventId, Collection<RegistrationStatus> statuses);

    long countByEventIdAndStatusIn(Long eventId, Collection<RegistrationStatus> statuses);

    boolean existsByEventId(Long eventId);

    List<Registration> findByVolunteerIdOrderByRegisteredAtDesc(Long volunteerId);

    List<Registration> findByEventIdOrderByRegisteredAtDesc(Long eventId);

    List<Registration> findByEventIdAndStatus(Long eventId, RegistrationStatus status);

    List<Registration> findAllByOrderByRegisteredAtDesc();

    List<Registration> findByStatusOrderByRegisteredAtDesc(RegistrationStatus status);

    long countByStatus(RegistrationStatus status);
}
