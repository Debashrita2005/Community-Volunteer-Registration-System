package com.bcet.club.repository;

import com.bcet.club.entity.Certificate;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    @EntityGraph(attributePaths = {"student", "event", "event.club"})
    Optional<Certificate> findByStudentIdAndEventId(Long studentId, Long eventId);

    @EntityGraph(attributePaths = {"student", "event", "event.club"})
    Optional<Certificate> findByCertificateNumber(String certificateNumber);

    @EntityGraph(attributePaths = {"student", "event", "event.club"})
    List<Certificate> findByStudentIdOrderByIssuedDateDesc(Long studentId);

    @EntityGraph(attributePaths = {"student", "event", "event.club"})
    List<Certificate> findByEventIdOrderByIssuedDateDesc(Long eventId);

    @EntityGraph(attributePaths = {"student", "event", "event.club"})
    List<Certificate> findAllByOrderByIssuedDateDesc();

    Optional<Certificate> findFirstByCertificateNumberStartingWithOrderByCertificateNumberDesc(String prefix);

    boolean existsByStudentIdAndEventId(Long studentId, Long eventId);

    long countByEventClubId(Long clubId);

    long countByEventId(Long eventId);
}
