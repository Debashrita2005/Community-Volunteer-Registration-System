package com.community.volunteer.repository;

import com.community.volunteer.entity.Registration;
import com.community.volunteer.entity.RegistrationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    @EntityGraph(attributePaths = {"volunteer", "event", "attendance"})
    Optional<Registration> findByVolunteerIdAndEventId(Long volunteerId, Long eventId);

    boolean existsByVolunteerIdAndEventIdAndStatusIn(
            Long volunteerId, Long eventId, Collection<RegistrationStatus> statuses);

    long countByEventIdAndStatusIn(Long eventId, Collection<RegistrationStatus> statuses);

    boolean existsByEventId(Long eventId);

    @EntityGraph(attributePaths = {"volunteer", "event", "attendance"})
    List<Registration> findByVolunteerIdOrderByRegisteredAtDesc(Long volunteerId);

    @EntityGraph(attributePaths = {"volunteer", "event", "attendance"})
    List<Registration> findByEventIdOrderByRegisteredAtDesc(Long eventId);

    @EntityGraph(attributePaths = {"volunteer", "event", "attendance"})
    List<Registration> findByEventIdAndStatus(Long eventId, RegistrationStatus status);

    @EntityGraph(attributePaths = {"volunteer", "event", "attendance"})
    List<Registration> findAllByOrderByRegisteredAtDesc();

    @EntityGraph(attributePaths = {"volunteer", "event", "attendance"})
    List<Registration> findByStatusOrderByRegisteredAtDesc(RegistrationStatus status);

    long countByStatus(RegistrationStatus status);

    @Query("""
        SELECT r.event.id, COUNT(r)
        FROM Registration r
        WHERE r.event.id IN :eventIds AND r.status IN :statuses
        GROUP BY r.event.id
        """)
    List<Object[]> countActiveByEventIds(
            @Param("eventIds") Collection<Long> eventIds,
            @Param("statuses") Collection<RegistrationStatus> statuses);

    @Query("""
        SELECT DISTINCT r.event.id
        FROM Registration r
        WHERE r.event.id IN :eventIds
        """)
    List<Long> findEventIdsWithAnyRegistration(@Param("eventIds") Collection<Long> eventIds);
}
