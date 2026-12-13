package com.bcet.club.repository;

import com.bcet.club.entity.Event;
import com.bcet.club.entity.EventStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

    @EntityGraph(attributePaths = {"club"})
    List<Event> findByClubIdOrderByDateFromAscStartTimeAsc(Long clubId);

    @EntityGraph(attributePaths = {"club"})
    List<Event> findByClubIdInOrderByDateFromAscStartTimeAsc(Collection<Long> clubIds);

    @EntityGraph(attributePaths = {"club"})
    List<Event> findByClubActiveTrueAndStatusAndDateToGreaterThanEqualOrderByDateFromAscStartTimeAsc(
            EventStatus status, LocalDate date);

    @EntityGraph(attributePaths = {"club"})
    List<Event> findByDateFromAndStatus(LocalDate dateFrom, EventStatus status);

    @EntityGraph(attributePaths = {"club"})
    List<Event> findAllByOrderByDateFromDescStartTimeDesc();

    long countByStatus(EventStatus status);

    @Query("""
        SELECT e.club.id, COUNT(e)
        FROM Event e
        WHERE e.club IS NOT NULL AND e.status <> :excludedStatus
        GROUP BY e.club.id
        """)
    List<Object[]> countActiveEventsByClub(@Param("excludedStatus") EventStatus excludedStatus);

    List<Event> findByClubIsNullAndStatusNotOrderByDateFromAscStartTimeAsc(EventStatus excludedStatus);
}
