package com.community.volunteer.repository;

import com.community.volunteer.entity.Certificate;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    @EntityGraph(attributePaths = {"volunteer", "event"})
    Optional<Certificate> findByVolunteerIdAndEventId(Long volunteerId, Long eventId);

    Optional<Certificate> findByCertificateNumber(String certificateNumber);

    @EntityGraph(attributePaths = {"volunteer", "event"})
    List<Certificate> findByVolunteerIdOrderByIssuedDateDesc(Long volunteerId);

    boolean existsByVolunteerIdAndEventId(Long volunteerId, Long eventId);
}
