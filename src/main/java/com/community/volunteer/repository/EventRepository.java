package com.community.volunteer.repository;

import com.community.volunteer.entity.Event;
import com.community.volunteer.entity.EventStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

    @EntityGraph(attributePaths = {"coordinator"})
    List<Event> findByCoordinatorIdOrderByDateAscStartTimeAsc(Long coordinatorId);

    List<Event> findByDateAndStatus(LocalDate date, EventStatus status);

    long countByStatus(EventStatus status);
}
